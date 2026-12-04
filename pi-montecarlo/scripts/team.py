#!/usr/bin/env python3
"""Helper for the ZIP workflow (Python 3.8+, standard library only).

  python scripts/team.py owners                 show which member owns which files
  python scripts/team.py manifest               (M1) record the current master as baseline (MANIFEST.sha256)
  python scripts/team.py pack M3 v2             (everyone) zip ONLY your changed files -> outbox/M3_v2.zip
  python scripts/team.py merge M3_v2.zip M3     (M1) check ownership, back up, and copy a member's files in
  python scripts/team.py merge M3_v2.zip M3 --force   (M1) allow files the member does not own

Use "python3" on Linux/macOS. If Python is not installed, zip your own files by hand (same folder paths).
"""
import fnmatch
import hashlib
import os
import sys
import time
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MANIFEST = "MANIFEST.sha256"
PJ = "src/main/java/pi/"
TJ = "src/test/java/pi/"

OWNERS = {
    "M1": ["README.md", "CHANGELOG.md", "VERSION.txt", ".gitignore", MANIFEST, "docs/*",
           "scripts/build.*", "scripts/test.*", "scripts/run.sh", "scripts/run.bat", "scripts/team.py",
           PJ + "SimulationConfig.java", PJ + "PiEstimator.java", PJ + "Main.java",
           PJ + "ExperimentResult.java", PJ + "Stats.java",
           TJ + "Assertions.java", TJ + "TestRunner.java", TJ + "SimulationConfigTest.java",
           TJ + "SplitPointsTest.java", TJ + "StatsTest.java", TJ + "ExperimentResultTest.java"],
    "M2": [PJ + "SequentialPiEstimator.java", PJ + "ErrorUtil.java",
           TJ + "SequentialPiEstimatorTest.java", TJ + "ErrorUtilTest.java", TJ + "AgreementTest.java"],
    "M3": [PJ + "ParallelPiEstimator.java", TJ + "ParallelPiEstimatorTest.java", TJ + "AgreementTest.java"],
    "M4": [PJ + "PiExperimentRunner.java", TJ + "PiExperimentRunnerTest.java",
           "scripts/run_all.sh", "scripts/run_all.bat", "results/*"],
    "M5": ["scripts/plot_results.py", "plots/*", "report/*"],
    "M6": ["slides/*", "docs/QA_LOG.md", "docs/RUBRIC_CHECKLIST.md", TJ + "EdgeCaseTest.java"],
}

SKIP_DIRS = {"out", ".git", "outbox", "_merge_backup", "__pycache__", ".idea", ".vscode"}


def owned_by(member, rel):
    return any(fnmatch.fnmatch(rel, pattern) for pattern in OWNERS[member])


def sha(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        digest.update(handle.read())
    return digest.hexdigest()


def all_files():
    result = []
    for folder, dirs, files in os.walk(ROOT):
        dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
        for name in files:
            if name == MANIFEST or name.endswith(".zip") or name == ".DS_Store":
                continue
            rel = os.path.relpath(os.path.join(folder, name), ROOT).replace(os.sep, "/")
            result.append(rel)
    return sorted(result)


def read_manifest():
    path = os.path.join(ROOT, MANIFEST)
    if not os.path.exists(path):
        return None
    table = {}
    with open(path, encoding="utf-8") as handle:
        for line in handle:
            if "  " in line:
                digest, rel = line.rstrip("\n").split("  ", 1)
                table[rel] = digest
    return table


def cmd_owners():
    for member, patterns in OWNERS.items():
        print(member + ":")
        for pattern in patterns:
            print("   " + pattern)


def cmd_manifest():
    with open(os.path.join(ROOT, MANIFEST), "w", encoding="utf-8") as handle:
        for rel in all_files():
            handle.write(sha(os.path.join(ROOT, rel)) + "  " + rel + "\n")
    print("Baseline written to " + MANIFEST + " (" + str(len(all_files())) + " files). Send the master ZIP to everyone.")


def cmd_pack(member, version):
    if member not in OWNERS:
        sys.exit("Unknown member '" + member + "'. Use one of: " + ", ".join(OWNERS))
    baseline = read_manifest()
    mine, foreign = [], []
    for rel in all_files():
        changed = baseline is None or baseline.get(rel) != sha(os.path.join(ROOT, rel))
        if not changed:
            continue
        (mine if owned_by(member, rel) else foreign).append(rel)
    if foreign:
        print("WARNING: these files changed but are NOT yours, so they are NOT in the ZIP:")
        for rel in foreign:
            print("   " + rel)
        print("   Ask the owner (python scripts/team.py owners) to make that change.")
    if not mine:
        print("Nothing to send: none of your files changed since the last master.")
        return
    os.makedirs(os.path.join(ROOT, "outbox"), exist_ok=True)
    target = os.path.join(ROOT, "outbox", member + "_" + version + ".zip")
    with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as archive:
        for rel in mine:
            archive.write(os.path.join(ROOT, rel), rel)
    print("Created " + target)
    for rel in mine:
        print("   + " + rel)
    print("Send it to M1 together with one changelog line (what you changed).")


def cmd_merge(zip_path, member, force):
    if member not in OWNERS:
        sys.exit("Unknown member '" + member + "'.")
    with zipfile.ZipFile(zip_path) as archive:
        names = [n for n in archive.namelist() if not n.endswith("/")]
        tops = {n.split("/")[0] for n in names}
        prefix = ""
        if len(tops) == 1 and not os.path.exists(os.path.join(ROOT, next(iter(tops)))):
            prefix = next(iter(tops)) + "/"
        entries = [(n, n[len(prefix):] if prefix else n) for n in names]
        bad = [rel for _, rel in entries if not owned_by(member, rel)]
        if bad and not force:
            print("REFUSED: " + member + " does not own these files:")
            for rel in bad:
                print("   " + rel)
            sys.exit("Ask the owner to send them, or use --force if you are sure.")
        backup = os.path.join(ROOT, "_merge_backup", member + "_" + time.strftime("%Y%m%d_%H%M%S"))
        for name, rel in entries:
            destination = os.path.join(ROOT, rel)
            if os.path.exists(destination):
                saved = os.path.join(backup, rel)
                os.makedirs(os.path.dirname(saved), exist_ok=True)
                with open(destination, "rb") as old, open(saved, "wb") as copy:
                    copy.write(old.read())
            os.makedirs(os.path.dirname(destination), exist_ok=True)
            with archive.open(name) as source, open(destination, "wb") as target:
                target.write(source.read())
            print("   merged " + rel)
    print("Done. Old versions saved in " + os.path.relpath(backup, ROOT) + " (if any existed).")
    print("Next: run scripts/test.sh (Windows: scripts\\test.bat), add a line to CHANGELOG.md,")
    print("      then 'python scripts/team.py manifest' and send the new master ZIP to everyone.")


def main(argv):
    if len(argv) >= 2 and argv[1] == "owners":
        cmd_owners()
    elif len(argv) >= 2 and argv[1] == "manifest":
        cmd_manifest()
    elif len(argv) == 4 and argv[1] == "pack":
        cmd_pack(argv[2].upper(), argv[3])
    elif len(argv) >= 4 and argv[1] == "merge":
        cmd_merge(argv[2], argv[3].upper(), "--force" in argv[4:])
    else:
        print(__doc__)


if __name__ == "__main__":
    main(sys.argv)
