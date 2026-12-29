#!/usr/bin/env python3
"""
Generate Eclipse p2 update site metadata (content.jar, artifacts.jar)
for EclipseLlama v2.1.0
"""
import argparse
import os
import shutil
import subprocess
import sys

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
UPDATESITE = os.path.join(REPO_ROOT, "docs", "updatesite")
PLUGINS = os.path.join(UPDATESITE, "plugins")
FEATURES = os.path.join(UPDATESITE, "features")

PLUGIN_JAR = os.path.join(PLUGINS, "com.eclipsellama.plugin_2.1.0.jar")
FEATURE_JAR = os.path.join(FEATURES, "com.eclipsellama.feature_2.1.0.jar")

def run(cmd, cwd=None):
    print(f"$ {cmd}")
    result = subprocess.run(cmd, shell=True, cwd=cwd, capture_output=True, text=True)
    if result.returncode != 0:
        print(f"  ERROR: {result.stderr}")
        return False
    if result.stdout.strip():
        print(f"  {result.stdout.strip()[:200]}")
    return True

def find_eclipse_path(cli_path=None):
    exe_name = "eclipse.exe" if sys.platform == "win32" else "eclipse"

    if cli_path:
        return cli_path

    env_path = os.environ.get("ECLIPSE_HOME") or os.environ.get("ECLIPSE_PATH")
    if env_path:
        return env_path

    which_eclipse = shutil.which("eclipse")
    if which_eclipse:
        return os.path.dirname(os.path.realpath(which_eclipse))

    candidates = []
    user_eclipse = os.path.join(os.path.expanduser("~"), "eclipse")
    if os.path.isdir(user_eclipse):
        try:
            for entry in os.scandir(user_eclipse):
                if entry.is_dir():
                    candidates.append(os.path.join(entry.path, "eclipse"))
        except OSError:
            pass
        candidates.append(user_eclipse)

    program_files = os.environ.get("ProgramFiles")
    if program_files:
        candidates.append(os.path.join(program_files, "Eclipse"))

    local_app_data = os.environ.get("LOCALAPPDATA")
    if local_app_data:
        candidates.append(os.path.join(local_app_data, "Programs", "Eclipse"))

    for candidate in candidates:
        if os.path.isfile(os.path.join(candidate, exe_name)):
            return candidate

    return None

def main():
    parser = argparse.ArgumentParser(description="Generate Eclipse p2 update site metadata.")
    parser.add_argument("--eclipse-path", help="Path to Eclipse installation directory (or set ECLIPSE_HOME).")
    args = parser.parse_args()

    # Verify jars exist
    if not os.path.exists(PLUGIN_JAR):
        print(f"Missing: {PLUGIN_JAR}")
        return 1
    if not os.path.exists(FEATURE_JAR):
        print(f"Missing: {FEATURE_JAR}")
        return 1
    
    print(f"Plugin JAR: {os.path.getsize(PLUGIN_JAR)} bytes")
    print(f"Feature JAR: {os.path.getsize(FEATURE_JAR)} bytes")
    
    # Use Eclipse p2 publisher to generate metadata
    # We need an Eclipse installation with p2 publisher app
    exe_name = "eclipse.exe" if sys.platform == "win32" else "eclipse"
    eclipse_path = find_eclipse_path(args.eclipse_path)
    if not eclipse_path or not os.path.isfile(os.path.join(eclipse_path, exe_name)):
        print("ERROR: Could not find Eclipse installation. Pass --eclipse-path or set ECLIPSE_HOME.")
        return 1

    # Generate p2 metadata
    eclipse_exe = os.path.join(eclipse_path, exe_name)
    updatesite_uri = UPDATESITE.replace(os.sep, "/")
    cmd = f'"{eclipse_exe}" -nosplash -application org.eclipse.equinox.p2.publisher.FeaturesAndBundlesPublisher -metadataRepository file:///{updatesite_uri} -artifactRepository file:///{updatesite_uri} -source {UPDATESITE} -compress -publishArtifacts'
    
    if not run(cmd):
        print("Failed to generate p2 metadata")
        return 1
    
    # Verify content.jar and artifacts.jar were updated
    for f in ["content.jar", "artifacts.jar"]:
        fp = os.path.join(UPDATESITE, f)
        if os.path.exists(fp):
            print(f"Generated: {fp} ({os.path.getsize(fp)} bytes)")
        else:
            print(f"Missing: {fp}")
            return 1
    
    print("Update site generation complete!")
    return 0

if __name__ == "__main__":
    sys.exit(main())