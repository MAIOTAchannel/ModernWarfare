"""撮影用クライアントの起動。公式ランチャーで 26.3 を入れてあることが前提。オフライン名で 127.0.0.1 の試験サーバーだけに使う。
使い方: python tools/camera/start.py <サーバーのポート> [幅 高さ]"""
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MC = Path(os.environ["APPDATA"]) / ".minecraft"
JDK = Path(os.environ.get("MW_JDK", r"C:\tools\jdk-25.0.4+7")) / "bin"
V = "26.3"
port, w, h = sys.argv[1], *(sys.argv[2:4] if len(sys.argv) > 3 else ("1280", "720"))
j = json.loads((MC / "versions" / V / f"{V}.json").read_text(encoding="utf-8"))
cp = [str(MC / "versions" / V / f"{V}.jar")]
for l in j["libraries"]:
    a, r = l.get("downloads", {}).get("artifact"), l.get("rules")
    if a and (not r or any(x["action"] == "allow" and x.get("os", {}).get("name", "windows") == "windows" for x in r)):
        cp.append(str(MC / "libraries" / a["path"]))
out = ROOT / "build" / "camera"
out.mkdir(parents=True, exist_ok=True)
subprocess.run([str(JDK / "javac.exe"), "-nowarn", "-encoding", "UTF-8", "-d", str(out), "-cp", ";".join(cp), str(ROOT / "tools" / "camera" / "Cam.java")], check=True)
game = ROOT / "run" / "client"
(game / "resourcepacks").mkdir(parents=True, exist_ok=True)
shutil.copy(ROOT / "src" / "main" / "resources" / "ModernWarfare-ResourcePack.zip", game / "resourcepacks" / "mw.zip")
opts = {"version": 5023, "pauseOnLostFocus": "false", "resourcePacks": '["vanilla","file/mw.zip"]', "guiScale": 3, "renderDistance": 24, "simulationDistance": 8, "maxFps": 60, "enableVsync": "false",
        "fov": 0.0, "entityDistanceScaling": 5.0, "soundCategory_master": 0.0, "tutorialStep": "none", "skipMultiplayerWarning": "true", "onboardAccessibility": "false", "joinedFirstServer": "true", "lang": "ja_jp", "narrator": 0,
        "inactivityFpsLimit": '"minimized"', "bobView": "true", "gamma": 0.6, "chatVisibility": 0}
(game / "options.txt").write_text("".join(f"{k}:{v}\n" for k, v in opts.items()), encoding="utf-8")
nat = out / "natives"
args = [str(JDK / "java.exe"), "-Xmx3G", "-XX:StackShadowPages=32", "--enable-native-access=ALL-UNNAMED", "--add-exports", "java.base/jdk.internal.misc=ALL-UNNAMED",
        f"-Dorg.lwjgl.system.SharedLibraryExtractPath={nat}", f"-Djna.tmpdir={nat}", f"-Dio.netty.native.workdir={nat}", "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8",
        "-cp", str(out) + ";" + ";".join(cp), "Cam", "--username", "MWCam", "--version", V, "--gameDir", str(game), "--assetsDir", str(MC / "assets"), "--assetIndex", j["assets"],
        "--uuid", "00000000000000000000000000000001", "--accessToken", "0", "--versionType", "release", "--width", w, "--height", h, "--quickPlayMultiplayer", f"127.0.0.1:{port}"]
nat.mkdir(exist_ok=True)
sys.exit(subprocess.run(args, cwd=game).returncode)
