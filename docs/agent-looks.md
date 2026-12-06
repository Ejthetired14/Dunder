# Agent looks (T-LOOK)

Custom agent sprites: hair, skin, outfit, accent, bottoms, shoes, facial hair, glasses.

## How it works
- `AgentEntity.look` (Room v9) is eleven dot-separated indices, see `AgentLook.encode()`. Empty = classic sprite from `avatarIndex`.
- `res/drawable-nodpi/agent_parts.png` (768x768) is 43 sheets of 96x128 px. Each sheet is 3 columns (left step, stand, right step) x 4 rows (down, left, right, up) of 32 px cells, the same layout as one character of `office_sprites.png`. Feet end on row 27.
- Tinted layers are grayscale shading, multiplied by the picked colour. Fixed layers (face, shirt under a jacket, glasses) hold real colours.
- `AgentLooks.sheet(context, encoded)` stacks the layers into one 96x128 bitmap and caches it (LruCache, 48). `OfficeWorld` and `AgentAvatar` draw from it when `look` is not empty.

## Sheet order (generator and `AgentLooks.kt` must agree)
0 skin, 1 face, 2 shoes, 3 glasses, 4-6 bottoms (trousers, skirt, shorts), 7-8 facial hair (moustache, beard),
9-26 tops (style s: 9+3s top, 10+3s under, 11+3s trim; styles: shirt+tie, t-shirt, suit, hoodie, cardigan, dress),
27-42 hair (style h: 27+2h behind body, 28+2h in front; styles: short, buzz, messy, long, bob, ponytail, afro, bald).
Draw order: hair back, skin, face, shoes, bottoms (not for dress), under, top, trim, facial hair, hair front, glasses.

## Changing the art
Edit `tools/sprite_gen/gen_agent_parts.py`, run `python3 tools/sprite_gen/gen_agent_parts.py` (needs Pillow), then
`python3 tools/sprite_gen/preview.py` to see sample looks in `out/preview.png`, then copy `out/agent_parts.png` to
`app/src/main/res/drawable-nodpi/`. To add a style, add its sheets in `build()`, update the indices above, the limits in `AgentLook.kt`, and the name lists.

![preview](agent-looks-preview.png)

## Known limits
Not pixel-identical to the hand-drawn classic sheet (same size, feet line, shading and outline style). No sitting or sleeping poses: agents at desks use the standing frame, like classic ones. Palettes are fixed swatches (no hex input yet).
