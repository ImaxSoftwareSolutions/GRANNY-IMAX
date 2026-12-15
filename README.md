# Granny Max (Android)

Native Kotlin & Jetpack Compose 3D Character Studio powered by OpenGL ES 3.0, rewritten for Android from the `ImaxSoftwareSolutions/GRANNY-MAX` asset repository (`indian-man-in-dhoti.zip`).

## Features Ported & Implemented
- **Real-Time OpenGL ES 3.0 Renderer**: Loads the extracted `MAN IN DHOTI.fbx` geometry (10 mesh parts, 23,204 triangles) and all 5 JPEG diffuse textures (`skin_base_color.jpg`, `eyes.jpg`, `skin.jpg`, `shirt.jpg`, `hair.jpg`).
- **67-Bone Skeletal Animation**: Smooth character-space forward kinematics supporting `Idle`, `Namaste`, `Walk`, `Wave`, and `Celebrate` poses.
- **Facial Morph Targets**: Real-time `mouthSmile` and `mouthOpen` blend shape sliders.
- **Look, Lighting & Camera Controls**: Multi-touch orbit/pinch-zoom/pan, camera presets (`Full Body`, `Portrait`, `Dhoti Detail`), studio lighting (`Warm Studio`, `Golden Hour`, `Dramatic Rim`), shading modes (`Textured`, `Clay Sculpt`, `Wireframe`), and customizable Dhoti border accents.
- **Mesh Part Inspector**: Per-part vertex/triangle telemetry and visibility toggles.
