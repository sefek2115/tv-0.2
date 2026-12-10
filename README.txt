MediaBlocks 0.2.0 - telewizory (maly / duzy / ogromny) i radio z YouTube, Fabric 26.1.2.

1) Wgraj WSZYSTKIE pliki z tego zipa luzem do repo na GitHubie (bez folderow).
2) Dodaj workflow: Add file -> Create new file -> nazwa: .github/workflows/build.yml
   i wklej zawartosc pliku build.yml (workflow sam uklada pliki w foldery przed buildem).
3) Actions -> ostatni przebieg -> Artifacts -> mediablocks-mod -> w srodku jest jar.

W GRZE (kazdy gracz, ktory ma ogladac / sluchac) potrzebuje w folderze mods:
  - mediablocks-0.2.0.jar
  - Fabric API
  - WATERMeDIA 3.0.4+            (Modrinth / CurseForge)
  - WATERMeDIA: Binaries 3.0.4+  (Modrinth / CurseForge)
Na serwerze wystarczy mediablocks + Fabric API.
Pierwszy link z YouTube moze ladowac sie dluzej (WaterMedia pobiera yt-dlp przy pierwszym uzyciu).
