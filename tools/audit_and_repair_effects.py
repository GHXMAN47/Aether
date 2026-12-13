#!/usr/bin/env python3
"""
Phase A: Audit and repair all existing broken/blank/no-op effects.
This tool scans effect JSON files, identifies issues, and generates a repair report.
"""

import json
import os
import sys
from pathlib import Path
from typing import Dict, List, Set, Tuple, Any

EFFECTS_DIR = Path("shared/assets/effects")
INDEX_FILE = EFFECTS_DIR / "index.json"

def load_index() -> List[str]:
    with open(INDEX_FILE) as f:
        return json.load(f)

def load_effect(effect_id: str) -> Dict[str, Any] | None:
    """Load an effect JSON file by ID."""
    effect_file = EFFECTS_DIR / f"{effect_id}.json"
    if effect_file.exists():
        with open(effect_file) as f:
            return json.load(f)
    return None

def audit_effect(effect: Dict[str, Any]) -> List[str]:
    """Audit a single effect for common issues. Returns list of issues found."""
    issues = []
    effect_id = effect.get("id", "unknown")
    
    # Check for missing required fields
    required_fields = ["id", "name", "description", "category", "sksl", "params"]
    for field in required_fields:
        if field not in effect:
            issues.append(f"Missing required field: {field}")
    
    # Check for empty SKSL
    sksl = effect.get("sksl", "")
    if not sksl or not sksl.strip():
        issues.append("Empty SKSL shader")
    elif "void main" not in sksl and "half4 main" not in sksl and "float4 main" not in sksl:
        issues.append("SKSL missing main() function")
    
    # Check params
    params = effect.get("params", [])
    if not params:
        issues.append("No parameters defined")
    else:
        for i, param in enumerate(params):
            if "name" not in param:
                issues.append(f"Param {i}: missing 'name'")
            if "type" not in param:
                issues.append(f"Param {i} ({param.get('name', '?')}): missing 'type'")
            if "default" not in param:
                issues.append(f"Param {i} ({param.get('name', '?')}): missing 'default'")
    
    # Check for no-op effects (pass-through only)
    if is_noop_effect(sksl):
        issues.append("Potential no-op effect (pass-through only)")
    
    # Check for blank/placeholder effects
    name = effect.get("name", "").lower()
    desc = effect.get("description", "").lower()
    if any(kw in name for kw in ["placeholder", "template", "test", "unused", "deprecated"]):
        issues.append("Name suggests placeholder/test effect")
    if any(kw in desc for kw in ["placeholder", "template", "test", "unused", "deprecated", "todo"]):
        issues.append("Description suggests placeholder/test effect")
    
    # Check thumbnail
    thumbnail = effect.get("thumbnail", "")
    if not thumbnail:
        issues.append("Missing thumbnail")
    else:
        thumb_path = EFFECTS_DIR / "thumb" / thumbnail
        if not thumb_path.exists():
            issues.append(f"Thumbnail file not found: {thumbnail}")
        elif thumb_path.stat().st_size == 0:
            issues.append(f"Thumbnail is 0 bytes: {thumbnail}")
    
    return issues

def is_noop_effect(sksl: str) -> bool:
    """Check if SKSL is essentially a pass-through/no-op."""
    # Normalize
    normalized = " ".join(sksl.lower().split())
    
    # Common no-op patterns
    noop_patterns = [
        "return sample",
        "return color",
        "return input",
        "return tex",
        "return texture",
        "= sample(",
        "= color(",
        "= input(",
        "= texture(",
    ]
    
    # Check if it's just returning the input
    for pattern in noop_patterns:
        if pattern in normalized:
            # But make sure it's not doing something else too
            if "mix(" not in normalized and "blend" not in normalized and "effect" not in normalized:
                return True
    return False

def find_duplicate_ids(index: List[str]) -> List[str]:
    """Find duplicate effect IDs in index."""
    seen = set()
    duplicates = []
    for eid in index:
        if eid in seen:
            duplicates.append(eid)
        seen.add(eid)
    return duplicates

def find_missing_files(index: List[str]) -> List[str]:
    """Find effects in index that don't have JSON files."""
    missing = []
    for eid in index:
        if load_effect(eid) is None:
            missing.append(eid)
    return missing

def find_orphan_files(index: List[str]) -> List[str]:
    """Find JSON files not listed in index."""
    orphans = []
    indexed_ids = set(index)
    
    for json_file in EFFECTS_DIR.glob("*.json"):
        eid = json_file.stem
        if eid not in indexed_ids:
            orphans.append(eid)
    return orphans

def main():
    print("=" * 60)
    print("PHASE A: EFFECT AUDIT")
    print("=" * 60)
    
    index = load_index()
    
    # Check index structure
    print(f"\nTotal effects in index: {len(index)}")
    
    # Find duplicates
    duplicates = find_duplicate_ids(index)
    if duplicates:
        print(f"\n❌ DUPLICATE IDs: {duplicates}")
    else:
        print("\n✅ No duplicate IDs")
    
    # Find missing files
    missing = find_missing_files(index)
    if missing:
        print(f"\n❌ MISSING FILES ({len(missing)}):")
        for eid in missing[:20]:
            print(f"  {eid}")
        if len(missing) > 20:
            print(f"  ... and {len(missing) - 20} more")
    else:
        print("\n✅ All indexed effects have files")
    
    # Find orphan files
    orphans = find_orphan_files(index)
    if orphans:
        print(f"\n⚠️  ORPHAN FILES not in index ({len(orphans)}):")
        for o in orphans[:20]:
            print(f"  {o}")
        if len(orphans) > 20:
            print(f"  ... and {len(orphans) - 20} more")
    else:
        print("\n✅ No orphan files")
    
    # Audit each effect
    print("\n" + "=" * 60)
    print("DETAILED EFFECT AUDIT")
    print("=" * 60)
    
    effects_with_issues = 0
    total_issues = 0
    noop_effects = []
    blank_effects = []
    
    for eid in index:
        effect = load_effect(eid)
        if effect is None:
            continue
        
        issues = audit_effect(effect)
        if issues:
            effects_with_issues += 1
            total_issues += len(issues)
            print(f"\n{eid}:")
            for issue in issues:
                print(f"  - {issue}")
                if "no-op" in issue.lower():
                    noop_effects.append(eid)
                if "placeholder" in issue.lower() or "template" in issue.lower():
                    blank_effects.append(eid)
    
    print("\n" + "=" * 60)
    print("SUMMARY")
    print("=" * 60)
    print(f"Effects audited: {len(index)}")
    print(f"Effects with issues: {effects_with_issues}")
    print(f"Total issues found: {total_issues}")
    print(f"Potential no-op effects: {len(noop_effects)}")
    print(f"Potential blank/placeholder effects: {len(blank_effects)}")
    
    if noop_effects:
        print(f"\nNo-op candidates: {', '.join(noop_effects[:20])}")
        if len(noop_effects) > 20:
            print(f"  ... and {len(noop_effects) - 20} more")
    
    if blank_effects:
        print(f"\nBlank/placeholder candidates: {', '.join(blank_effects[:20])}")
        if len(blank_effects) > 20:
            print(f"  ... and {len(blank_effects) - 20} more")
    
    # Generate repair report
    report = {
        "summary": {
            "total_effects": len(index),
            "effects_with_issues": effects_with_issues,
            "total_issues": total_issues,
            "noop_candidates": noop_effects,
            "blank_candidates": blank_effects,
            "duplicates": duplicates,
            "missing_files": missing,
            "orphan_files": orphans,
        },
        "details": {}
    }
    
    # Save detailed report
    report_path = Path("tools/audit_report.json")
    with open(report_path, "w") as f:
        json.dump(report, f, indent=2)
    print(f"\n📄 Detailed report saved to {report_path}")
    
    # Return non-zero if critical issues found
    if duplicates or missing:
        return 1
    return 0

if __name__ == "__main__":
    sys.exit(main())