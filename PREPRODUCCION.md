# Preproducción y producción

| | Preproducción | Producción |
|---|---|---|
| Rama | `develop` | `main` |
| Web | https://develop.festes-illes.pages.dev | https://festes-illes.pages.dev |
| Backend | https://festes-api-pre.onrender.com | https://festes-api.onrender.com |
| Base de datos (Neon) | `festes_pre` (rol `festes_pre`) | `festes_prod` |
| Datos | **Inventados, nunca reales** | Reales |
| Se nota en | Franja "PREPRODUCCIÓN" abajo y emails con `[PRE]` | — |

## Día a día

```
git checkout develop
# … cambios …
git add -A
git commit -m "Lo que sea"
git push                      # se despliega solo en PREPRODUCCIÓN
```

Pruébalo en https://develop.festes-illes.pages.dev. Cuando esté bien, **pásalo a producción**:

1. GitHub → **Pull requests → New pull request**: base `main` ← compare `develop` → **Create pull request**.
2. Espera a que los tests (CI) salgan en verde ✓.
3. **Merge pull request** → se despliega solo en PRODUCCIÓN.
4. En tu PC: `git checkout develop` y sigue trabajando ahí.

Si alguna vez arreglas algo directamente en `main`, tráelo a develop: `git checkout develop`, `git merge main`, `git push`.

## Reglas
- En pre, **solo datos inventados** (como en el laboratorio de la VM).
- **Credenciales distintas** en pre y prod (base de datos, JWT, contraseña del panel). Si se filtra una de pre, prod sigue a salvo.
- El backend de pre **no** va en UptimeRobot: Render gratis da ~750 h/mes en total y prod ya las usa. Pre se duerme y tarda ~30 s en despertar.
- Las fotos de pre van a la carpeta `festes-pre` de Cloudinary.
