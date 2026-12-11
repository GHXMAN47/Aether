#!/usr/bin/env python3
"""Port valid missing visual effects from NovaEditor APK into Aether SkSL ES2 JSONs."""
import json
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
import zipfile
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
EFFECTS_DIR = ROOT / "shared/assets/effects"
THUMB_DIR = EFFECTS_DIR / "thumb"
INDEX_PATH = EFFECTS_DIR / "index.json"
APK_PATH = Path("/sdcard/Download/NovaEditor-0.1127.0.apk")

VALID_CATEGORIES = {
    "color", "drawing", "blur", "distort", "procedural",
    "3d", "move", "repeat", "key", "opacity", "text", "other"
}

CAT_MAP = {
    "color": "color",
    "cor": "color",
    "colorize": "color",
    "stylize": "drawing",
    "estilizar": "drawing",
    "drawing": "drawing",
    "desenho": "drawing",
    "blur": "blur",
    "desfoque": "blur",
    "distort": "distort",
    "distorcer": "distort",
    "procedural": "procedural",
    "generate": "procedural",
    "gerar": "procedural",
    "3d": "3d",
    "move": "move",
    "transform": "move",
    "repeat": "repeat",
    "repetir": "repeat",
    "key": "key",
    "chave": "key",
    "matte": "key",
    "opacity": "opacity",
    "opacidade": "opacity",
    "transition": "opacity",
    "transicao": "opacity",
    "text": "text",
    "texto": "text",
    "light": "color",
    "luz": "color",
    "glow": "color",
    "brilho": "color",
    "glitch": "distort",
    "vhs": "distort",
    "retro": "color",
    "film": "color",
    "filme": "color",
    "grain": "procedural",
    "noise": "procedural",
    "other": "other",
}

EXCLUDE_SUBSTRS = (
    "rendercommand", "model_", "ui_", "camera_", "raytracing",
    "audio-spectrum", "audio-waveform", "slider-control", "checkbox-control",
    "angle-control", "point-control", "color-control", "layer-control",
    "apply-color-lut", "lut", "audiovisualization",
)

UNSUPPORTED_PARAM_TAGS = {
    "lut", "liquify-mesh", "malha", "flare", "hue-disc",
    "cycle", "caminho", "node-grading", "xyz",
}

SKSL_HEADER_SAMPLE = """float4 _sample(float2 uv) {
    half4 c = image.eval(clamp(uv * size, float2(0.5), max(size - 0.5, float2(0.5))));
    float a = float(c.a);
    return a > 0.0001 ? float4(float3(c.rgb) / a, a) : float4(0.0);
}

half4 _premul(float4 c) {
    float4 clamped = clamp(c, 0.0, 1.0);
    return half4(half3(clamped.rgb) * half(clamped.a), half(clamped.a));
}
"""

SUITE_COLORS = {
    "Boris FX": ("#F59E0B", "#78350F"),
    "Red Giant": ("#EF4444", "#7F1D1D"),
    "After Effects": ("#A78BFA", "#3B0764"),
    "Blurr": ("#EC4899", "#831843"),
    "Node Video": ("#10B981", "#064E3B"),
    "CapCut": ("#22D3EE", "#164E63"),
    "Nova": ("#60A5FA", "#1E3A8A"),
}


def canonical_key(stem: str) -> str:
    s = stem.lower()
    if s.startswith("nv-blurrr-"):
        s = "blurr" + s[len("nv-blurrr-"):]
    elif s.startswith("nv-nodevideo-assetstore-"):
        s = "nv" + s[len("nv-nodevideo-assetstore-"):]
    elif s.startswith("nv-nodevideo-"):
        s = "nv" + s[len("nv-nodevideo-"):]
    elif s.startswith("nv-"):
        s = "nv" + s[len("nv-"):]
    elif not s.startswith((
        "ae-", "cc-", "bcc-", "sapphire-", "mblooks-", "tc-", "uni-",
        "capcut-", "blurr-", "nv-", "nova-", "gm-"
    )):
        s = "nova" + s
    return re.sub(r"[^a-z0-9]", "", s)


def suite_for_key(key: str) -> str:
    if key.startswith(("ae", "cc")):
        return "After Effects"
    if key.startswith(("bcc", "sapphire")):
        return "Boris FX"
    if key.startswith(("mblooks", "tc", "uni")):
        return "Red Giant"
    if key.startswith("nv"):
        return "Node Video"
    if key.startswith("blurr"):
        return "Blurr"
    if key.startswith("capcut"):
        return "CapCut"
    return "Nova"


def map_category(raw_cat: str, name: str, key: str) -> str:
    c = (raw_cat or "").strip().lower()
    if c in CAT_MAP:
        return CAT_MAP[c]
    nl = (name + " " + key).lower()
    if any(k in nl for k in ("blur", "bokeh", "defocus", "smear", "sharpen", "usm")):
        return "blur"
    if any(k in nl for k in ("glow", "color", "hue", "sat", "tint", "toner", "lut", "grade", "lumetri", "exposure", "contrast", "vignette", "duotone", "quadtone", "bleach", "mojo", "invert")):
        return "color"
    if any(k in nl for k in ("warp", "distort", "ripple", "shake", "glitch", "displace", "lens", "optics", "liquid", "glass", "wave", "fisheye", "bulge", "twirl")):
        return "distort"
    if any(k in nl for k in ("wipe", "dissolve", "fade")):
        return "opacity"
    if any(k in nl for k in ("texture", "noise", "grain", "plasma", "gradient", "flare", "rays", "sparkle", "glint", "fire", "rain", "frost")):
        return "procedural"
    if any(k in nl for k in ("edge", "emboss", "etch", "halftone", "toon", "manga", "paint", "mosaic", "pixel", "scanline", "crt")):
        return "drawing"
    return "other"


def parse_color_hex(val: str) -> str:
    v = (val or "#FFFFFFFF").strip()
    if not v.startswith("#"):
        v = "#" + v
    if re.fullmatch(r"#[0-9a-fA-F]{6}", v):
        return "#FF" + v[1:]
    if re.fullmatch(r"#[0-9a-fA-F]{8}", v):
        return v
    return "#FFFFFFFF"


def parse_params(root: ET.Element):
    params = []
    input_tex = None
    buffer_texs = set()
    seen_ids = set()

    for el in root.findall("./params/*"):
        tag = el.tag
        if tag in ("tip", "section", "orient"):
            continue
        if tag in UNSUPPORTED_PARAM_TAGS:
            return None, None, None
        pid = (el.attrib.get("id") or "").strip()
        if tag == "texture":
            src = (el.attrib.get("src") or "content").strip()
            if src in ("content", "layer", "image", "original") and input_tex is None:
                input_tex = pid
            elif src == "buffer":
                buffer_texs.add(pid)
            elif src not in ("content", "layer", "image", "original", "buffer"):
                return None, None, None
            continue
        if not pid or pid in seen_ids:
            continue
        seen_ids.add(pid)
        label = (el.attrib.get("label-en") or el.attrib.get("label") or pid).strip()
        if tag in ("slider", "spinner"):
            mn = float(el.attrib.get("min", 0.0))
            mx = float(el.attrib.get("max", 1.0))
            if mn > mx:
                mn, mx = mx, mn
            df = float(el.attrib.get("default", mn))
            df = max(mn, min(mx, df))
            step = float(el.attrib.get("passo", el.attrib.get("step", 0.01)))
            if step <= 0:
                step = 0.01
            ptype = "angle" if tag == "spinner" else "float"
            params.append({"id": pid, "label": label, "type": ptype, "default": df, "min": mn, "max": mx, "step": step})
        elif tag == "switch":
            df = (el.attrib.get("default") or "false").strip().lower() in ("true", "1", "yes")
            params.append({"id": pid, "label": label, "type": "switch", "default": df})
        elif tag == "selector":
            opts = [(o.attrib.get("label-en") or o.attrib.get("label") or o.text or f"Option {i}").strip()
                    for i, o in enumerate(el.findall("option"))]
            if not opts:
                opts = ["Default"]
            df = int(float(el.attrib.get("default", 0)))
            df = max(0, min(len(opts) - 1, df))
            params.append({"id": pid, "label": label, "type": "choice", "default": df, "options": opts})
        elif tag == "point":
            dx = float(el.attrib.get("defaultX", el.attrib.get("x", 0.5)))
            dy = float(el.attrib.get("defaultY", el.attrib.get("y", 0.5)))
            params.append({"id": pid, "label": label, "type": "point", "default": [dx, dy]})
        elif tag == "color":
            params.append({"id": pid, "label": label, "type": "color", "default": parse_color_hex(el.attrib.get("default", "#FFFFFFFF"))})
        else:
            return None, None, None

    return params, (input_tex or "inputImg"), buffer_texs


def replace_texelfetch(s: str, input_tex: str) -> str:
    pat = re.compile(rf"\btexelFetch\s*\(\s*{re.escape(input_tex)}\s*,")
    while True:
        m = pat.search(s)
        if not m:
            break
        i = m.end()
        depth = 1
        comma_idx = -1
        while i < len(s) and depth > 0:
            ch = s[i]
            if ch == "(":
                depth += 1
            elif ch == ")":
                depth -= 1
                if depth == 0:
                    break
            elif ch == "," and depth == 1:
                comma_idx = i
            i += 1
        if depth != 0 or comma_idx == -1:
            break
        coord_expr = s[m.end():comma_idx].strip()
        rep = f"_sample((float2({coord_expr}) + 0.5) / max(size, float2(1.0)))"
        s = s[:m.start()] + rep + s[i + 1:]
    return s


def inline_defines_and_arrays(s: str) -> str | None:
    # Inline simple object-like #define NAME VALUE
    defines = {}
    out_lines = []
    for line in s.splitlines():
        m = re.match(r"^\s*#define\s+([A-Za-z_]\w*)\s+([^/\n]+?)\s*(?://.*)?$", line)
        if m and "(" not in m.group(1):
            defines[m.group(1)] = m.group(2).strip()
            continue
        out_lines.append(line)
    s = "\n".join(out_lines)
    for k, v in defines.items():
        s = re.sub(rf"\b{re.escape(k)}\b", f"({v})", s)

    if re.search(r"^\s*#", s, re.M):
        return None

    # Convert `const float NAME[N] = float[N](...);` into helper `float NAME_at(int idx)`
    arr_pat = re.compile(
        r"(?:const\s+)?(float|int|half|float2|float3|float4)\s+(\w+)\s*\[\s*\d+\s*\]\s*=\s*\1\s*\[\s*\d+\s*\]\s*\(([^;]+)\)\s*;",
        re.S,
    )
    while True:
        m = arr_pat.search(s)
        if not m:
            break
        rtype, name, body = m.group(1), m.group(2), m.group(3)
        # Split top-level commas in body
        items = []
        depth = 0
        cur = []
        for ch in body:
            if ch == "(":
                depth += 1
            elif ch == ")":
                depth -= 1
            if ch == "," and depth == 0:
                items.append("".join(cur).strip())
                cur = []
            else:
                cur.append(ch)
        if cur:
            items.append("".join(cur).strip())
        if not items or len(items) > 32:
            return None
        fn_lines = [f"{rtype} {name}_at(int _idx) {{"]
        for i, item in enumerate(items[:-1]):
            fn_lines.append(f"    if (_idx == {i}) return {item};")
        fn_lines.append(f"    return {items[-1]};")
        fn_lines.append("}")
        s = s[:m.start()] + "\n".join(fn_lines) + s[m.end():]
        s = re.sub(rf"\b{re.escape(name)}\s*\[([^\]]+)\]", rf"{name}_at(int(\1))", s)

    if re.search(r"\b(float|int|half|float2|float3|float4)\s*\[\d+\]\s*\(", s):
        return None
    return s


def translate_glsl_to_sksl(raw_glsl: str, params: list, input_tex: str, buffer_texs: set, passes: list) -> str | None:
    s = raw_glsl.replace("\r\n", "\n")
    # Strip #version / precision / existing uniform declarations (re-emitted cleanly from params)
    s = re.sub(r"^\s*#version\b.*$", "", s, flags=re.M)
    s = re.sub(r"^\s*precision\b.*$", "", s, flags=re.M)
    s = re.sub(r"^\s*(?:layout\([^)]*\)\s*)?uniform\s+[^;]+;\s*$", "", s, flags=re.M)

    # Basic GLSL -> SkSL types
    type_map = {
        "vec2": "float2", "vec3": "float3", "vec4": "float4",
        "mat2": "float2x2", "mat3": "float3x3", "mat4": "float4x4",
        "ivec2": "int2", "ivec3": "int3", "ivec4": "int4",
        "uvec2": "int2", "uvec3": "int3", "uvec4": "int4",
        "uint": "int",
    }
    for k, v in type_map.items():
        s = re.sub(rf"\b{k}\b", v, s)

    s = inline_defines_and_arrays(s)
    if s is None:
        return None

    # Unsupported GLSL ES3 / desktop constructs we cannot trivially emulate
    if re.search(r"\b(dFdx|dFdy|fwidth|samplerCube|sampler3D|image2D|texelFetchOffset|textureGrad|textureLod)\b", s):
        return None
    # Bitwise ops
    s_nocomm = re.sub(r"//.*", "", s)
    if re.search(r"(?<![&|])(&|\||\^)(?![&|=])|<<|>>", s_nocomm):
        return None

    # Rename param `size` -> `paramSize` before expanding built-in `size`
    for p in params:
        if p["id"] == "size":
            p["id"] = "paramSize"
            s = re.sub(r"\bsize\b", "paramSize", s)

    # Nova engine built-in uniforms
    s = re.sub(r"\bacBufferNoPonto\s*\(", "(", s)
    s = re.sub(r"\bacScreenNorm\b", "(coord / max(size, float2(1.0)))", s)
    s = re.sub(r"\bacTexelSize\b", "(1.0 / max(size, float2(1.0)))", s)
    s = re.sub(r"\bacEscalaDePixel\b", "1.0", s)
    s = re.sub(r"\bacTamanho\b|\bacResolution\b|\bacTamanhoDaTela\b|\bacTamanhoDaCamada\b", "size", s)
    s = re.sub(r"\bacAspecto\b|\bacAspect\b", "(size.x / max(size.y, 1.0))", s)
    s = re.sub(r"\bacTempo\b|\bacTime\b|\bu_time\b|\biTime\b|\b_Time\.y\b", "time", s)
    s = re.sub(r"\b_Time\.yy\b", "float2(time)", s)
    s = re.sub(r"\bu_resolution\b|\biResolution\b", "size", s)
    s = re.sub(r"\bacCamada\b|\bacEntradaAlemDaTela\b|\bacProporcaoDoNode\b", "float2(1.0)", s)
    s = re.sub(r"\bacEntradaDePe\b|\bacRascunho\b", "0", s)
    s = re.sub(r"\bacParaTela\b|\bacCamadaParaTela\b", "float3x3(1.0)", s)
    s = re.sub(r"\bwhile\s*\(\s*true\s*\)", "for (int _it = 0; _it < 64; _it++)", s)

    # textureSize(tex, 0) -> int2(size)
    s = re.sub(r"\btextureSize\s*\(\s*\w+\s*,\s*0\s*\)", "int2(size)", s)
    # texelFetch(tex, p, 0) -> _sample((float2(p) + 0.5) / max(size, float2(1.0)))
    s = replace_texelfetch(s, input_tex)
    if "texelFetch(" in s:
        return None

    # texture / texture2D on input_tex, Mask, SourceTexMirror, originalImg, sourceImg
    s = re.sub(r"\b(?:texture|texture2D)\s*\(\s*Mask\s*,[^)]+\)", "float4(1.0)", s)
    s = re.sub(rf"\b(?:texture|texture2D)\s*\(\s*(?:{re.escape(input_tex)}|SourceTexMirror|originalImg|sourceImg)\s*,", "_sample(", s)

    # If there is a single buffer texture (e.g. hblur / mH) and acPass is used,
    # map intermediate buffer reads to _sample(...) as a single-stage fallback when safe,
    # or reject multi-buffer chains that require distinct intermediate shaders.
    if len(buffer_texs) == 1 and "acPass" in s:
        buf = next(iter(buffer_texs))
        s = re.sub(rf"\b(?:texture|texture2D)\s*\(\s*{re.escape(buf)}\s*,", "_sample(", s)
        s = re.sub(r"\bacPass\b", "1", s)
    elif "acPass" in s:
        return None

    for b in buffer_texs:
        if re.search(rf"\b(?:texture|texture2D)\s*\(\s*{re.escape(b)}\s*,", s):
            return None
    if re.search(r"\b(?:texture|texture2D)\s*\(", s):
        return None

    # clamp(int(...), lo, hi) -> int(clamp(..., float(lo), float(hi)))
    s = re.sub(
        r"\bclamp\s*\(\s*int\s*\(([^()]+(?:\([^()]*\)[^()]*)*)\)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*\)",
        r"int(clamp(\1, float(\2), float(\3)))",
        s,
    )

    # float uniforms used as bool
    float_param_ids = [p["id"] for p in params if p["type"] in ("float", "angle", "choice", "switch")]
    for u in float_param_ids:
        s = re.sub(rf"\bif\s*\(\s*{u}\s*\)", f"if ({u} > 0.5)", s)
        s = re.sub(rf"\bif\s*\(\s*!\s*{u}\s*\)", f"if ({u} <= 0.5)", s)
        s = re.sub(rf"(?<=[=(,:\s]){u}\s*\?", f"({u} > 0.5) ?", s)
        s = re.sub(rf"(?<=[=(,:\s])!\s*{u}\s*\?", f"({u} <= 0.5) ?", s)

    # Convert void main() + fragColor -> half4 main(float2 coord) + float4 _fragColor
    m_main = re.search(r"\bvoid\s+main\s*\(\s*\)\s*\{", s)
    if not m_main:
        return None
    s = s[:m_main.start()] + "half4 main(float2 coord) {\n    float4 _fragColor = float4(0.0);" + s[m_main.end():]
    s = re.sub(r"\b(?:fragColor|gl_FragColor)\b", "_fragColor", s)
    # Replace bare `return;` inside main() with `return _premul(_fragColor);`
    main_idx = s.find("half4 main(float2 coord)")
    pre_main = s[:main_idx]
    in_main = s[main_idx:]
    in_main = re.sub(r"\breturn\s*;", "return _premul(_fragColor);", in_main)
    # Ensure final closing brace of main returns _premul(_fragColor) if it doesn't end with return
    last_brace = in_main.rfind("}")
    if last_brace == -1:
        return None
    tail = in_main[:last_brace].rstrip()
    if not re.search(r"return\s+_premul\([^;]*\)\s*;$", tail):
        in_main = tail + "\n    return _premul(_fragColor);\n}" + in_main[last_brace + 1:]
    s = pre_main + in_main

    # Build uniform declarations
    uni_lines = [
        "uniform shader image;",
        "uniform float2 size;",
        "uniform float time;",
    ]
    for p in params:
        pid = p["id"]
        if p["type"] == "point":
            uni_lines.append(f"uniform float2 {pid};")
        elif p["type"] == "color":
            uni_lines.append(f"layout(color) uniform half4 {pid};")
        else:
            uni_lines.append(f"uniform float {pid};")

    # Replace float4(colorParam.rgb) / colorParam usage if needed (half4 works in SkSL)
    return "\n".join(uni_lines) + "\n\n" + SKSL_HEADER_SAMPLE + "\n" + s.strip()


def main():
    existing_files = list(EFFECTS_DIR.glob("*.json"))
    existing_keys = {p.stem for p in existing_files}
    existing_names = {
        json.loads(p.read_text()).get("name", "").lower().strip()
        for p in existing_files
        if p.name not in ("index.json", "releases.json", "foreign.json")
    }

    dry_run = "--dry-run" in sys.argv
    ported_by_suite = Counter()
    skip_reasons = Counter()
    new_keys = []

    with zipfile.ZipFile(APK_PATH) as z:
        prontas = {
            Path(n).stem.lower(): n
            for n in z.namelist()
            if n.startswith("assets/effects/prontas/") and n.endswith(".webp")
        }
        xmls = sorted(n for n in z.namelist() if n.startswith("assets/effects/") and n.endswith(".xml"))
        for n in xmls:
            stem = Path(n).stem
            if stem.startswith(("toji-", "um-")) or "-um-" in stem:
                skip_reasons["excl_toji_um"] += 1
                continue
            if any(tok in stem.lower() for tok in EXCLUDE_SUBSTRS):
                skip_reasons["excl_internal_or_stub"] += 1
                continue
            key = canonical_key(stem)
            if key in existing_keys:
                skip_reasons["already_exists_key"] += 1
                continue
            norm = stem.replace("-", "").replace("_", "")
            if norm in existing_keys or (stem.startswith("am-") and norm[2:] in existing_keys):
                skip_reasons["already_exists_key"] += 1
                continue

            try:
                root = ET.fromstring(z.read(n).decode("utf-8", errors="replace"))
            except Exception:
                skip_reasons["bad_xml"] += 1
                continue

            name_en = (root.attrib.get("name-en") or root.attrib.get("name") or stem).strip()
            if name_en.lower() in existing_names:
                skip_reasons["already_exists_name"] += 1
                continue

            shaders = [el.text or "" for el in root.findall(".//shader")]
            if not shaders or not any(sh.strip() for sh in shaders):
                skip_reasons["no_shader"] += 1
                continue
            if len(shaders) > 1 or root.find(".//iterations") is not None:
                skip_reasons["multipass_complex"] += 1
                continue

            params, input_tex, buffer_texs = parse_params(root)
            if params is None:
                skip_reasons["unsupported_param_or_tex"] += 1
                continue

            passes = root.findall(".//passes/pass")
            sksl = translate_glsl_to_sksl(shaders[0], params, input_tex, buffer_texs, passes)
            if sksl is None:
                skip_reasons["es3_unconvertible"] += 1
                continue

            cat = map_category(root.attrib.get("category", ""), name_en, key)
            desc = (root.attrib.get("desc-en") or root.attrib.get("desc") or f"{name_en} visual effect.").strip()
            if not desc.endswith((".", "!", "?")):
                desc += "."

            suite = suite_for_key(key)
            ported_by_suite[suite] += 1
            existing_keys.add(key)
            existing_names.add(name_en.lower())
            new_keys.append((key, name_en, suite, cat))

            if not dry_run:
                obj = {
                    "id": key,
                    "name": name_en,
                    "category": cat,
                    "description": desc,
                    "params": params,
                    "sksl": sksl,
                }
                (EFFECTS_DIR / f"{key}.json").write_text(json.dumps(obj, indent=1, ensure_ascii=False) + "\n")
                thumb_out = THUMB_DIR / f"{key}.webp"
                c1, c2 = SUITE_COLORS.get(suite, ("#60A5FA", "#1E3A8A"))
                subprocess.run(
                    ["magick", "-size", "192x192", f"radial-gradient:{c1}-{c2}", "-quality", "85", str(thumb_out)],
                    check=True,
                )

    if not dry_run and new_keys:
        idx = json.loads(INDEX_PATH.read_text())
        for key, _, _, _ in new_keys:
            if key not in idx:
                idx.append(key)
        INDEX_PATH.write_text(json.dumps(idx, indent=1) + "\n")

    print("Ported total:", sum(ported_by_suite.values()))
    print("By suite:", dict(ported_by_suite))
    print("Skip reasons:", dict(skip_reasons))


if __name__ == "__main__":
    main()
