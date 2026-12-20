VurgClient (Fabric, Minecraft 1.21.11)

GET THE JAR WITHOUT INSTALLING ANYTHING (GitHub builds it)
1. Create a free account at github.com, then click + > New repository (name it vurgclient, Public or Private).
2. On the new repo page click "uploading an existing file", unzip this project and drag EVERYTHING
   from inside the vurgclient folder into the page (including the hidden .github folder, the gradle
   folder, gradlew, src ...). Click Commit changes.
   Tip: if the .github folder does not upload by drag and drop, use Add file > Create new file,
   type  .github/workflows/build.yml  as the name and paste the contents of that file.
3. Open the Actions tab. The "build" run starts automatically (about 3-5 minutes).
4. When it shows a green check, open the run and download "Artifacts" at the bottom. Unzip it:
   vurgclient-1.0.0.jar is your mod (ignore the -sources jar).
5. Put the jar in .minecraft/mods with Fabric Loader and Fabric API for 1.21.11.

BUILD ON YOUR OWN COMPUTER
Install JDK 21 or newer, open a terminal in this folder, run:  ./gradlew build   (Windows: gradlew build)
The jar is in build/libs/.

USE
Right Shift opens the menu (Right Shift or Esc closes it). Tabs on the left:
  Combat  - Kill Aura toggle, range, target players
  Visuals - ESP, saturation, contrast, brightness, gamma boost,
            color filter, custom colors (ESP outline, menu accent), reset
Visual settings are saved to .minecraft/config/vurgclient.properties.
The key can be rebound in Options > Controls > Key Binds.

NOTES
- Brightness, Gamma, Color Filter and Custom Colors are exact.
- Saturation and Contrast fade the image toward gray (100% = normal, lower = flatter).
  They are drawn as a screen overlay under the HUD, so F1 (hide HUD) also hides them.
