# Asia (Chinese) edition

`default.xex` SHA-256 `0cd7b9fa3957de08...`. Created with
`tools/editions/crear_arbol.py cht tools/editions/asia/tabla.tsv <xex> --parejas
tools/editions/asia/parejas_corregidas.json`.

`parejas_corregidas.json` follows the other editions. `tabla.tsv` is committed here although
the other editions do not ship theirs: it is the address map that `emparejar.py` produces from
the reference and this edition's executables, and shipping it means a player needs only their own
disc, not a PAL Spanish one as well. It holds nothing but addresses, section names
(`.text`, `.rdata`, `.data`, `.embsec_`) and match verdicts -- no game content.

The XEX and every file derived from it stay out of the repository, as everywhere else:
`crear_arbol.py` regenerates `app_cht/` from `app/` plus these two files.

## The addresses it cannot translate

`crear_arbol.py` exits with 1 and prints `SIN TRADUCCION SEGURA (revisar a mano)` when a source of `app/`
mentions a reference address with no safe verdict in `tabla.tsv`. The tree is written anyway; the message
asks for a review. The list after the v0.8.2 merge (60 addresses) was reviewed on 2026-12-06 and none of
them is reached by a normal run of this edition:

- `nfsmw_nativo_ganchos.cpp` (3): inside comments about NFS Carbon's shader setters.
- `nfsmw_red_sonda.cpp` (54): the LAN connection probe, whose hooks return immediately unless the
  `nfsmw_red_sonda` cvar is set, and it defaults to false. Neither cvar is in the launcher's options.
- `nfsmw_panoramico.cpp` (3): the `lr` values that gate the Hor+ camera correction. They never match
  here, so `Corregir()` is not called and the hooks only keep their own state -- and the feature itself
  is behind `nfsmw_proporcion_pantalla`, which defaults to 0.0 (16:9, as on the Xbox 360).

`emparejar.py` pairs functions and data it can anchor on: only 342 of the 57,303 rows of `tabla.tsv` are
`.rdata`, and a return address in the middle of a function is not a pair either. So the list grows every
time `app/` gains a file that reads the game's data or its own `lr` by address, and it shrinks when
`--parejas` or a wider `datos_por_referencias.py` run supplies the pair. Nothing in it needs a change to
`app_cht/` to ship.
