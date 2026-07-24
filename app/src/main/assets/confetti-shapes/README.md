# HOHO Confetti Shapes

These original SVG source shapes are used by the score celebration:

- `star.svg`
- `heart.svg`
- `sparkle.svg`
- `ribbon.svg`

For Android 7 performance, the matching paths are precompiled in
`QuizAppScreen.kt` instead of parsing SVG files on every animation frame. This
follows the `canvas-confetti` recommendation to prepare custom paths during
development and reuse the result at runtime.
