# Instrucciones para Claude

Lee **CONTEXT.md** al empezar: ahí está qué es el proyecto, su estructura, los entornos y las decisiones tomadas.
Habla siempre en castellano. Antes de tocar código, explica el plan y espera confirmación.

## Ramas y Git
- Se trabaja en **`develop`** (preproducción). `main` es producción.
- **Nunca** hagas `push`, `merge` ni commits directos a `main`.
- Los pull requests van siempre **contra `develop`**. El paso de `develop` a `main` lo decide la persona, tras probar en preproducción.
- **Nunca borres la rama `develop`**, ni en local ni en GitHub (tampoco con `--delete-branch` al fusionar).
- Revisa `git status` y `git diff` antes de cada commit. Nunca subas secretos: `application-local.properties`, `.env`, claves, tokens.
- Antes de `git push`, `gh pr create` o `gh pr merge`, pide confirmación.

## Antes de cada commit
- Backend: `cd backend; .\mvnw.cmd test`
- Frontend: `cd frontend; npm test; npm run build`
- Si algo falla, no hagas commit: arréglalo o explica el problema.

## Reglas del código
- El esquema de la base de datos solo cambia con **migraciones Flyway nuevas** (`V<n>__descripcion.sql`). Nunca edites una migración ya aplicada, ni siquiera sus comentarios.
- Comentarios solo para explicar el **porqué** (seguridad, RGPD, límites de Render…), nunca lo que el código ya dice. Los comentarios de los tests se mantienen.
- Nada de datos personales en los logs ni en los avisos en directo (SSE).
- Para HTML, CSS y JavaScript del navegador, sigue Modern Web Guidance (objetivo: *Baseline widely available*).
- Nunca uses datos de producción fuera de producción.
