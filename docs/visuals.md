# Local model visuals

Put models in `config/Yaris/Models`. On the Models tab, select a file or clear the current model. A background worker parses the selected mesh. The client thread installs the latest result and releases the previous textures.

- OBJ supports triangular and polygon faces, relative indices, sibling MTL files, diffuse colors and simple sibling diffuse maps.
- GLB and single-buffer glTF support triangle primitives, base color and embedded textures with float UVs. Standalone glTF accepts a data URI or a local sibling binary buffer.
- Floating, orbit and beat-triggered particle modes share the scale, count and radius controls. The speed control is shared with the audio effects. Particle lifetime and threshold only affect particle mode.
- Limits include 100,000 vertices and triangles per mesh, 128 instances, 200,000 triangles per frame, and 16 textures up to 2048×2048. Heavy models can reach the frame budget before every instance is drawn.
- Full scene transforms, skeletal animation, sparse accessors and complete PBR materials are unsupported.
