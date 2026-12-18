# Порт на 1.21.11 (статус)

Версии (если Gradle скажет, что какой-то нет, возьмите ближайшую новую на fabricmc.net/develop):
- Loom 1.14, Yarn 1.21.11+build.3, Loader 0.18.1, Fabric API 0.140.0+1.21.11, Java 21

Ожидаемо ломается при первой сборке:
1. Мировой рендер: Extras, Gfx, Sky (купол), Flair.world, More.world, Wings/Halo и т.п.
   В 1.21.5+ рендер разделён на extraction и drawing, RenderLayer/VertexConsumer работают иначе.
2. Миксины в quarry_client.risky.mixins.json (камера, зум, руки, туман). Они "required: false", поэтому мод всё равно загрузится.
3. HUD: HudRenderCallback может быть помечен устаревшим.

Порядок работ: собрать -> прислать лог ошибок -> чинить по кругу.

## Раунд 1 (сделано автоматически)
- Fabric API: WorldRenderEvents/WorldRenderContext теперь в пакете `...rendering.v1.world`.
- Камера: позиция через `Gfx.camPos(ctx)`, углы через `Gfx.camYaw()/camPitch()`.
- RenderLayer.getLightning/getDebugQuads/getLines -> RenderLayers.lightning()/debugQuads()/lines().
- DrawContext: Matrix3x2fStack (pushMatrix/popMatrix/translate(x,y)/scale(x,y)/rotate), drawTexture с RenderPipelines.GUI_TEXTURED.
- Nametags: матрицы проекции берутся в событии END_EXTRACTION.
- Временно отключены (папка disabled/): HatLayer (шапка на игроке), FogMixin (туман).
