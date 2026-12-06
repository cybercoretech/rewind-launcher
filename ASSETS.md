# Assets

Every font, glyph and pack bundled with Rewind is listed here with its source and licence. The build never downloads anything; fonts were fetched once at development time and committed.

## Fonts

All fonts are from the `google/fonts` repository at commit `ea38d571f5afd617cab890d5e86377c75ced3e99` and are licensed under the SIL Open Font License 1.1. Licence texts are in `feature/theme/src/main/assets/licenses/`.

| Font | File | Source | Licence |
|---|---|---|---|
| VT323 | `vt323.ttf` | https://github.com/google/fonts/blob/ea38d571f5afd617cab890d5e86377c75ced3e99/ofl/vt323/VT323-Regular.ttf | OFL-1.1 |
| IBM Plex Mono Regular | `ibm_plex_mono_regular.ttf` | https://github.com/google/fonts/blob/ea38d571f5afd617cab890d5e86377c75ced3e99/ofl/ibmplexmono/IBMPlexMono-Regular.ttf | OFL-1.1 |
| IBM Plex Mono Bold | `ibm_plex_mono_bold.ttf` | https://github.com/google/fonts/blob/ea38d571f5afd617cab890d5e86377c75ced3e99/ofl/ibmplexmono/IBMPlexMono-Bold.ttf | OFL-1.1 |
| Orbitron (variable) | `orbitron.ttf` | https://github.com/google/fonts/blob/ea38d571f5afd617cab890d5e86377c75ced3e99/ofl/orbitron/Orbitron%5Bwght%5D.ttf | OFL-1.1 |
| Exo 2 (variable) | `exo2.ttf` | https://github.com/google/fonts/blob/ea38d571f5afd617cab890d5e86377c75ced3e99/ofl/exo2/Exo2%5Bwght%5D.ttf | OFL-1.1 |
| Silkscreen | `silkscreen.ttf` | https://github.com/google/fonts/blob/ea38d571f5afd617cab890d5e86377c75ced3e99/ofl/silkscreen/Silkscreen-Regular.ttf | OFL-1.1 |

## Theme packs

Phosphor, Neon Grid and Beveled are original to Rewind (`feature/theme/src/main/assets/packs/`). Plain is defined in code. Names and styles are era-inspired; none recreates a real OS or device.

## Glyphs

The Rewind glyph pack v1 is 85 vector drawables on a 24 x 24 viewport with a flat white fill, drawn from scratch for Rewind as a few bold primitives each (circles, rounded rectangles, polygons and arcs). Nothing is copied or traced from Material Symbols, Font Awesome, Nova, Niagara, any icon pack or any real product. The launcher tints them with the active pack's gradient and cuts the scanlines in code. `feature/theme/src/main/res/xml/rewind_appfilter.xml` maps well-known apps to a glyph; apps without an entry get the glyph of the role they play (dialer, camera, ...).

| Glyph | File | Source and licence |
|---|---|---|
| `rw_glyph_phone` | `feature/theme/src/main/res/drawable/rw_glyph_phone.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_messages` | `feature/theme/src/main/res/drawable/rw_glyph_messages.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_contacts` | `feature/theme/src/main/res/drawable/rw_glyph_contacts.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_camera` | `feature/theme/src/main/res/drawable/rw_glyph_camera.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_gallery` | `feature/theme/src/main/res/drawable/rw_glyph_gallery.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_browser` | `feature/theme/src/main/res/drawable/rw_glyph_browser.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_settings` | `feature/theme/src/main/res/drawable/rw_glyph_settings.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_clock` | `feature/theme/src/main/res/drawable/rw_glyph_clock.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_calendar` | `feature/theme/src/main/res/drawable/rw_glyph_calendar.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_mail` | `feature/theme/src/main/res/drawable/rw_glyph_mail.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_maps` | `feature/theme/src/main/res/drawable/rw_glyph_maps.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_music` | `feature/theme/src/main/res/drawable/rw_glyph_music.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_files` | `feature/theme/src/main/res/drawable/rw_glyph_files.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_store` | `feature/theme/src/main/res/drawable/rw_glyph_store.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_calculator` | `feature/theme/src/main/res/drawable/rw_glyph_calculator.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_notes` | `feature/theme/src/main/res/drawable/rw_glyph_notes.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_recorder` | `feature/theme/src/main/res/drawable/rw_glyph_recorder.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_wallet` | `feature/theme/src/main/res/drawable/rw_glyph_wallet.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_health` | `feature/theme/src/main/res/drawable/rw_glyph_health.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_devices` | `feature/theme/src/main/res/drawable/rw_glyph_devices.xml` | original, drawn for Rewind, GPL-3.0-or-later |
| `rw_glyph_ai` | `feature/theme/src/main/res/drawable/rw_glyph_ai.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_cloud` | `feature/theme/src/main/res/drawable/rw_glyph_cloud.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_document` | `feature/theme/src/main/res/drawable/rw_glyph_document.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_editor` | `feature/theme/src/main/res/drawable/rw_glyph_editor.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_pdf` | `feature/theme/src/main/res/drawable/rw_glyph_pdf.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_scan` | `feature/theme/src/main/res/drawable/rw_glyph_scan.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_search` | `feature/theme/src/main/res/drawable/rw_glyph_search.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_security` | `feature/theme/src/main/res/drawable/rw_glyph_security.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_slides` | `feature/theme/src/main/res/drawable/rw_glyph_slides.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_spreadsheet` | `feature/theme/src/main/res/drawable/rw_glyph_spreadsheet.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_tasks` | `feature/theme/src/main/res/drawable/rw_glyph_tasks.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_translate` | `feature/theme/src/main/res/drawable/rw_glyph_translate.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_vpn` | `feature/theme/src/main/res/drawable/rw_glyph_vpn.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_authenticator` | `feature/theme/src/main/res/drawable/rw_glyph_authenticator.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_automation` | `feature/theme/src/main/res/drawable/rw_glyph_automation.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_battery` | `feature/theme/src/main/res/drawable/rw_glyph_battery.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_code` | `feature/theme/src/main/res/drawable/rw_glyph_code.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_device_info` | `feature/theme/src/main/res/drawable/rw_glyph_device_info.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_keyboard` | `feature/theme/src/main/res/drawable/rw_glyph_keyboard.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_network` | `feature/theme/src/main/res/drawable/rw_glyph_network.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_notifications` | `feature/theme/src/main/res/drawable/rw_glyph_notifications.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_passwords` | `feature/theme/src/main/res/drawable/rw_glyph_passwords.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_server` | `feature/theme/src/main/res/drawable/rw_glyph_server.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_speed` | `feature/theme/src/main/res/drawable/rw_glyph_speed.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_terminal` | `feature/theme/src/main/res/drawable/rw_glyph_terminal.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_wifi` | `feature/theme/src/main/res/drawable/rw_glyph_wifi.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_forum` | `feature/theme/src/main/res/drawable/rw_glyph_forum.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_games` | `feature/theme/src/main/res/drawable/rw_glyph_games.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_headphones` | `feature/theme/src/main/res/drawable/rw_glyph_headphones.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_movies` | `feature/theme/src/main/res/drawable/rw_glyph_movies.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_news` | `feature/theme/src/main/res/drawable/rw_glyph_news.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_private_chat` | `feature/theme/src/main/res/drawable/rw_glyph_private_chat.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_radio` | `feature/theme/src/main/res/drawable/rw_glyph_radio.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_social` | `feature/theme/src/main/res/drawable/rw_glyph_social.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_sound` | `feature/theme/src/main/res/drawable/rw_glyph_sound.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_tv` | `feature/theme/src/main/res/drawable/rw_glyph_tv.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_video` | `feature/theme/src/main/res/drawable/rw_glyph_video.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_video_call` | `feature/theme/src/main/res/drawable/rw_glyph_video_call.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_voicemail` | `feature/theme/src/main/res/drawable/rw_glyph_voicemail.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_bank` | `feature/theme/src/main/res/drawable/rw_glyph_bank.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_card` | `feature/theme/src/main/res/drawable/rw_glyph_card.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_carrier` | `feature/theme/src/main/res/drawable/rw_glyph_carrier.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_charts` | `feature/theme/src/main/res/drawable/rw_glyph_charts.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_coffee` | `feature/theme/src/main/res/drawable/rw_glyph_coffee.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_delivery` | `feature/theme/src/main/res/drawable/rw_glyph_delivery.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_food` | `feature/theme/src/main/res/drawable/rw_glyph_food.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_heart` | `feature/theme/src/main/res/drawable/rw_glyph_heart.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_id` | `feature/theme/src/main/res/drawable/rw_glyph_id.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_launcher` | `feature/theme/src/main/res/drawable/rw_glyph_launcher.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_money` | `feature/theme/src/main/res/drawable/rw_glyph_money.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_shopping` | `feature/theme/src/main/res/drawable/rw_glyph_shopping.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_utility` | `feature/theme/src/main/res/drawable/rw_glyph_utility.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_adjust` | `feature/theme/src/main/res/drawable/rw_glyph_adjust.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_books` | `feature/theme/src/main/res/drawable/rw_glyph_books.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_car` | `feature/theme/src/main/res/drawable/rw_glyph_car.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_downloads` | `feature/theme/src/main/res/drawable/rw_glyph_downloads.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_drawing` | `feature/theme/src/main/res/drawable/rw_glyph_drawing.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_find` | `feature/theme/src/main/res/drawable/rw_glyph_find.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_help` | `feature/theme/src/main/res/drawable/rw_glyph_help.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_learning` | `feature/theme/src/main/res/drawable/rw_glyph_learning.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_private_browser` | `feature/theme/src/main/res/drawable/rw_glyph_private_browser.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_theme` | `feature/theme/src/main/res/drawable/rw_glyph_theme.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_transfer` | `feature/theme/src/main/res/drawable/rw_glyph_transfer.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_travel` | `feature/theme/src/main/res/drawable/rw_glyph_travel.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
| `rw_glyph_weather` | `feature/theme/src/main/res/drawable/rw_glyph_weather.xml` | original, drawn for Rewind (generated by `tools/glyphs/glyphgen.py`), GPL-3.0-or-later |
