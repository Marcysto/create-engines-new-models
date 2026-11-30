# Hand-made models and textures

Most of the mod's models and textures are drawn by scripts in `tools/`, which write over what is there. A file listed in
`tools/handmade.txt` is left alone, so it can be made by hand, in Blockbench or any editor.

## Replacing a model

1. Find the file the game uses under `src/main/resources/assets/create_engines/models/block/`. A part is usually a folder
   with `block.json`, `item.json` and sometimes more, one per moving or optional piece (the piston is `cylinder/piston.json`).
2. Save yours over it, with the same name and place. In Blockbench use a Java Block/Item model and export it. IDs,
   blockstates and recipes need no change.
3. Add its path to `tools/handmade.txt`:

   ```
   models/block/cylinder/piston.json
   textures/block/piston_steel.png
   ```

   `*` stands for any run of characters, so `models/block/turbocharger/*` covers a whole folder.
4. Run the tests:

   ```
   ./gradlew check
   ```

A model that Blockbench exported carries a `credit` line. Leave it in: if the file is not listed, the generator stops
instead of writing over it, and the build fails. A file made in another editor has no such mark, so **list it before the
next generator run**.

Textures go under `textures/`, named in the model as `create_engines:block/name` (Blockbench may write a bare file name,
which the game shows as the missing texture). A new texture is safe from the generators unless one of them draws that name,
but list it all the same.

To go back to the generated version, remove the line, delete the file and run the generator.

## What a model has to keep

The generated file shows each of these; read it before replacing it.

* **Moving parts** (piston, rod, valve, crank, cam, rotor, flywheel wheel) are posed by code. Draw them about the same axis
  and inside the same envelope.
* **Hitboxes** follow the shape. A model that changes shape changes its outline in the same change
  (`HitboxFitTest`). That test reads `from` and `to` only and takes no account of element rotation.
* **Faces stay inside their texture** (`ModelUvAssetsTest`, [SMOKE.md](SMOKE.md#why-these-methods)).
* **Tinted faces.** Casings and cased shafts and cogwheels take dye through `tintindex` 0.
* **Composite models** (`"loader": "neoforge:composite"`, such as the dual-mass flywheel) have named child models.
  Blockbench cannot export these: make each child there and put its elements into the file by hand.
* **Copies.** The riveted, louvred and window clad shafts and cogwheels are copied from the plain
  `engine_cased_shaft`, `engine_cased_cogwheel` and `engine_cased_large_cogwheel` block models, with the `casing` texture
  swapped. A hand-made plain one passes to them at the next run unless they are listed too.
* Some parts have tests of their own shape (the `*ModelsTest` and `*ModelTest` classes). If one fails, change the model.

Drawing a model another way is a visible change: it goes in the changelog like any other, and an existing part needs the
author's approval first.

## Adding a generator

A new script that writes a model or texture calls `may_write(path)` from `tools/handmade.py` before it does, and is added
to the list in `tools/test_handmade.py`.
