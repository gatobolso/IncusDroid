# Third-party notices

IncusDroid's own code is released under the MIT License (see [LICENSE](LICENSE)).
The app bundles the following third-party components, which keep their own licenses:

| Component | Location | License |
|---|---|---|
| [spice-html5](https://gitlab.freedesktop.org/spice/spice-html5) | `app/src/main/assets/spice/` | LGPL-3.0-or-later ([COPYING.LESSER](app/src/main/assets/spice/COPYING.LESSER), [COPYING](app/src/main/assets/spice/COPYING)) |
| jsbn / RSA / PRNG by Tom Wu (bundled with spice-html5) | `app/src/main/assets/spice/thirdparty/` | BSD-style (notice kept in each file) |
| [xterm.js](https://github.com/xtermjs/xterm.js) and `@xterm/addon-fit` | `app/src/main/assets/xterm/` | MIT ([LICENSE](app/src/main/assets/xterm/LICENSE)) |

The spice-html5 files are included unmodified in source form, so they can be
replaced or modified as the LGPL requires.
