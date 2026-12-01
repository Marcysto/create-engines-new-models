# Hand-made models and textures

You can replace any of the mod's models or textures with your own, made in [Blockbench](https://www.blockbench.net) or
any other editor. You do not need to write code.

Most of these files are drawn by scripts in `tools/`, which write over what is there. Listing your file in
`tools/handmade.txt` tells the scripts to leave it alone.

All paths below are inside `src/main/resources/assets/create_engines/` unless they start with `tools/` or `docs/`.

## Before you start

You need:

* a copy of this repository;
* Blockbench, and an image editor if you are painting textures;
* a Java 21 development kit (JDK), to run the tests and the game.

You send your work as a [pull request](#sending-your-work), which is how the author approves it. You do not need to ask
first.

## Replacing a model, step by step

1. **Find the file.** Models are in `models/block/`. A part is usually a folder holding several files, such as
   `block.json` (the placed block), `item.json` (in the inventory) and one for each moving or optional piece (the piston
   is `cylinder/piston.json`). [Some parts are several files](#parts-made-of-several-files).
2. **Open the original and keep it open for reference.** It shows the size, position, axis and texture names yours has to
   match. Starting from it is easier than starting empty.
3. **Edit it** as a *Java Block/Item* model, reading [what a model has to keep](#what-a-model-has-to-keep).
4. **Export it over the original**, with the same name and in the same folder. Block IDs, blockstates and recipes need no
   change.
5. **List it** in `tools/handmade.txt`, one path per line. `*` stands for any run of characters, so the last line here
   covers a whole folder:

   ```
   models/block/cylinder/piston.json
   textures/block/piston_steel.png
   models/block/turbocharger/*
   ```

6. **Run the tests** from the repository's top folder. On Windows:

   ```powershell
   .\gradlew check
   ```

   On macOS or Linux it is `./gradlew check`. The first run downloads a lot and takes a while.
7. **Look at it in the game** with `.\gradlew runClient`. Place the part facing several ways, run it, and look at the item
   in your inventory. The tests cannot tell whether it looks right.

A model Blockbench exported carries a `credit` line. Leave it in: if such a file is not listed, the script stops instead
of writing over it, and the tests fail. A file from another editor has no such mark, so **list it before anyone runs the
scripts**, or your work is overwritten.

To go back to the generated version, remove the line from the list, delete the file and run
`python tools/generate_models.py` (or the script that draws that texture).

## Textures

* Save them as PNG files under `textures/`. A model names `textures/block/piston_steel.png` as
  `create_engines:block/piston_steel`, with no `.png`.
* List them in `tools/handmade.txt` too, even new ones.
* To change only how a part looks, painting over its texture is the simplest way: no model changes. Search `models/` for
  the texture's name first, because every model that uses it changes with it.
* Some textures are animated, with a `.png.mcmeta` file beside the picture. List both.

## What a model has to keep

### Texture names

A model has a `textures` section that gives each texture a short name, and each face asks for one by that name with a `#`
in front:

```json
"textures": {
  "pipe": "create_engines:block/intake_pipe",
  "flange": "create_engines:block/intake_flange",
  "particle": "create_engines:block/copper"
}
```

A face then says `"texture": "#pipe"`.

* **Keep the original short names** (`pipe`, `flange` and so on). The code and the tests look some of them up. Blockbench
  may name a texture you add `0` or `1`.
* **Keep the full path.** Blockbench may write a bare file name such as `intake_pipe`, which shows as the purple and black
  "missing texture". In Blockbench, set the texture's namespace to `create_engines` and its folder to `block`, or fix the
  line in a text editor.
* **Keep `particle`**, or [set it](#particle-texture) again.
* **Compare the other top-level lines** with the original after exporting, such as `parent`, `render_type` and `loader`,
  and put back any that went missing. Without `render_type`, see-through parts such as the air intake's grille can turn
  solid.

### Particle texture

The `particle` line picks the texture of the bits that fly off when a block is hit or broken, or run across.

In Blockbench, right-click the texture in the **Textures** panel and choose **Use for Particles**. Or add the line to the
exported file by hand, inside `textures`, with the [full path](#texture-names):

```json
"particle": "create_engines:block/copper"
```

It is a texture's path, not a `#` name from a face, and no face has to use that texture. Keep the PNG under
`textures/block/`.

**If it does not show**, check that the line is in the file the game reads it from. Setting it in a moving piece
(such as `cylinder/piston.json`), an `arm_*.json` file or `item.json` does nothing for the placed block.

| Block | Set `particle` in |
|---|---|
| Most blocks | `block.json` |
| Blocks with several placed models, such as the cylinder heads, rotor housing, cased cogwheels and flare stack (`lit.json`) | Each placed model: it is read for its own states |
| Pipe parts | `core.json`, even when a different core or an arm is on screen |
| Batteries | `block_j00000.json`, for every joined shape |

A part under casing breaks into the casing's texture instead.

### Limits of the game

* Cubes stay between -16 and 32 on every axis (the block itself is 0 to 16).
* A cube can be turned about one axis only, by -45, -22.5, 0, 22.5 or 45 degrees. Any other angle makes the whole model
  show as missing.
* Every cube needs at least one face. Delete a cube you have emptied.

### Faces

* **Stay inside the texture.** A face's UV may not run more than half a pixel past the picture's edge, or it shows stray
  colour from another texture. This happens to cubes that stick out of the block while their UV is automatic: move the UV
  back inside by hand.
* **Do not lay two faces on top of each other.** Two faces looking the same way, in the same place, flicker in game
  (z-fighting). Move one by a small amount, such as 0.01, or remove it.
* **Dyed parts.** Casings, and cased shafts and cogwheels, take dye on faces with `tintindex` 0. Keep it.

### Size and movement

* **Moving parts** (piston, rod, valve, crank, cam, rotor, flywheel wheel) are moved by code. Draw them about the same
  axis and inside the same space as the original.
* **Hitboxes.** The outline you see when you aim at a block, and what you bump into, are set in code. If your shape
  differs, they have to change in the same change. If you cannot edit Java, note that in your pull request. The test (`HitboxFitTest`) reads each
  cube's corners and ignores its rotation.

### Parts made of several files

Redraw every file that shows the thing you changed, or the old look comes back in some situations.

| Part | What to know |
|---|---|
| Pipe parts (`intake_manifold`, `exhaust_manifold`, `throttle`, `maf_sensor`, `heat_exchanger`) | `core*.json` is the middle. Six `arm_*.json` files are the pipe stubs, one for each direction. |
| Cylinder heads | Separate `block*.json` files for each combination of fitted extras (injector, plug, coil and so on). |
| Composite models (`"loader": "neoforge:composite"`, such as the cast flywheel's `disc.json`) | Made of named child models. Blockbench cannot export these: make each child there, then paste its cubes into the file in a text editor. |
| Cased shafts and cogwheels | The riveted, louvred and window versions are copied from the plain `engine_cased_shaft`, `engine_cased_cogwheel` and `engine_cased_large_cogwheel`, with the `casing` texture swapped. Your plain one is passed on to them at the next script run unless they are listed too. |

## Extra rules for some parts

These parts have tests of their own. Read the test file for exact figures: each is in
`src/test/java/com/createengines/`.

| Part | Must stay true | Test |
|---|---|---|
| Intake manifold, throttle, MAF sensor | The arms use the names `pipe` and `flange` for `intake_pipe` and `intake_flange`, and give their faces a `uv` | `IntakeExhaustModelsTest` |
| Air intake | Uses `intake_bell`, and `grille` under that name; stays cutout; keeps an open mouth | `IntakeExhaustModelsTest`, `PortModelsTest` |
| Air intake and exhaust outlet | Stay inside the block, with a back plate at least as wide as a pipe flange. The outlet keeps an open bore and the lip where the rain cap sits | `PortModelsTest` |
| Intercooler, air filter, muffler, soot trap | Reach both ends of the block, with no overlapping faces | `IntakeExhaustModelsTest` |
| Pipe parts | No arm face overlaps a core face | `IntakeExhaustModelsTest` |
| Precision cylinder head | No overlapping faces | `PrecisionHeadZFightTest` |
| Battery | A fixed set of files for joined sides and charge levels | `BatteryModelsTest` |
| Cast and dual-mass flywheels | Shaft, size, balance, symmetry and texture names of the wheel | `CastFlywheelModelTest`, `DualMassFlywheelModelTest`, `DualMassSplitModelTest` |
| Blown gasket, broken apex seals | Stick out on all four sides, in a texture the sound part does not use, under the name `gasket` or `seal`. The broken seals stay clear of the rotor | `DamageReadsAfarAssetsTest`, `ApexWreckAssetsTest` |
| Connecting rods | Each kind looks different | `CylinderRodModelTest` |

## When a test fails

The output names the test, such as `IntakeExhaustModelsTest > theIntakePipesWearTheirOwnTextures() FAILED`. For the full
message, open `build/reports/tests/test/index.html` in a browser. It usually names the file or part; the line number
points to the check in the test file.

Change the model, not the test. If your design cannot meet a rule, leave the test as it is, open your pull request anyway
and [note the exception](#sending-your-work).

| Failing test or symptom | Likely cause | Fix |
|---|---|---|
| `theIntakePipesWearTheirOwnTextures` | Texture names changed to `0` or `1`, a bare or different texture path, or JSON saved without the space after `:` (this check compares the exact text) | Restore the [`textures` lines](#texture-names) as `"pipe": "create_engines:block/intake_pipe"` and point the faces at `#pipe` and `#flange` |
| `theIntakeIsCutoutAndUsesTheGrille` | In `air_intake/block.json`, the `render_type` line was lost in export, or the texture named `grille` was renamed or pointed elsewhere. A missing line shows as a `NullPointerException` | Put back `"render_type": "minecraft:cutout",` below `parent`, and `"grille": "create_engines:block/grille"` under `textures`, with the grille faces on `#grille` |
| `HandmadeAssetsTest`, `everyBlockbenchExportIsListed` | An exported model is not in the list | Add it to `tools/handmade.txt` |
| `everyListedLineNamesAFile` | A typo in the list, or a file that was moved | Correct the path |
| `everyTextureAHandMadeModelNamesExists` | A texture is missing or misspelt | Add the PNG or fix the name |
| `noFaceRunsOutsideItsTexture` | A UV past the texture's edge | Move that face's UV inside |
| A test mentioning z-fighting or planes | Overlapping faces | Move or remove one |
| `noModelTurnsAnElementByAnAngleTheGameRefuses` | A cube turned by another angle | Use one of the allowed angles |
| `HitboxFitTest` | The shape no longer matches the outline | Match the original shape, or have the outline changed with it |
| Purple and black in game | A missing texture, or a model the game refused to load | Check the texture paths, then the [limits](#limits-of-the-game) |

## Sending your work

Open a pull request on GitHub with the model and texture files and your `tools/handmade.txt` change together, so none of
them arrives without the others. In its description, say:

* which parts you redrew and how they look different (a screenshot from the game helps);
* any exceptions: a test that still fails or a rule your design breaks, and why;
* anything left to do, such as a hitbox that needs changing in code.

The author reviews it there and decides on the exceptions. Merging it is the approval.

## When the repository moves on and your files conflict

The mod keeps changing while you draw, so Git may report a conflict in a file you replaced. Models and pictures cannot
usefully be merged line by line: **keep your whole file, then redo by hand anything important from the new one.**

Commit your own work first. The commands below work in PowerShell and in a macOS or Linux terminal, on your branch.

1. Fetch the latest version. The first line is needed only once (if it says `upstream` already exists, carry on):

   ```
   git remote add upstream https://github.com/R-unic/create-engines.git
   git fetch upstream
   ```

2. Start the merge without finishing it:

   ```
   git merge --no-commit --no-ff upstream/master
   ```

3. See what changed upstream in each file you replaced, whether or not Git reported a conflict in it. Git can quietly mix
   two versions of a model into a broken one.

   ```
   git diff HEAD...upstream/master -- src/main/resources/assets/create_engines/models/block/cylinder/piston.json
   ```

   No output means upstream did not touch it. For a picture, Git only says that it differs.

4. Keep your version of each such file (this also marks its conflict as solved):

   ```
   git checkout HEAD -- src/main/resources/assets/create_engines/models/block/cylinder/piston.json
   ```

5. If `tools/handmade.txt` conflicts, open it, keep the lines from **both** sides, delete the lines starting with
   `<<<<<<<`, `=======` and `>>>>>>>`, then run `git add tools/handmade.txt`.
6. If step 3 showed changes, such as a new texture name, piece or size, make the same change to your model. To open the
   new version for reference, find the file on GitHub.
7. Run `git status`. If files you did not draw are still listed as conflicting, take the repository's version with
   `git checkout upstream/master -- <path>`, unless you changed them on purpose.
8. [Run the tests and look in the game](#replacing-a-model-step-by-step), then finish and send it:

   ```
   git add src/main/resources/assets/create_engines tools/handmade.txt
   git commit --no-edit
   git push
   ```

If it goes wrong before the commit, `git merge --abort` puts everything back as it was after your last commit. If a file
you replaced was moved or deleted upstream, say so in your pull request.

## For script writers

A new script that writes a model or texture calls `may_write(path)` from `tools/handmade.py` before it does, and is added
to the list in `tools/test_handmade.py`.
