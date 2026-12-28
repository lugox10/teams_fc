# Branch protection — `lugotfcx`

Objetivo: impedir que se haga merge a `lugotfcx` si el gate de calidad no está verde. El workflow `E2E + K6 Smoke` publica dos checks independientes: `e2e-smoke` y `k6-smoke`. Para que el gate sea todo-o-nada hay que exigir **ambos**.

## Pasos en GitHub (branch protection clásica)
1. Abrir el repositorio en GitHub y entrar en **Settings → Branches**.
2. En *Branch protection rules*, pulsar **Add rule** (o *Add branch protection rule*).
3. En **Branch name pattern**, escribir `lugotfcx` y confirmar que el patrón coincide con la rama base de los PRs.
4. Marcar **Require status checks to pass before merging**.
5. En la lista de status checks, buscar y seleccionar:
   - `e2e-smoke`
   - `k6-smoke`

   Son los nombres de los jobs del workflow `E2E + K6 Smoke`. El nombre del workflow no es un único check combinado. Si solo se selecciona `e2e-smoke`, un fallo de K6 no bloqueará el merge.
6. Marcar **Require branches to be up to date before merging** para que el PR se reevalúe contra el último `lugotfcx` antes de mergear.
7. Guardar con **Save changes** (puede pedir confirmación).

Los checks aparecen en el buscador después de haberse ejecutado al menos una vez en un PR hacia `lugotfcx`. Si aún no aparecen, abrir o actualizar un PR y volver a la configuración.

## Verificación
- Abrir un PR hacia `lugotfcx` y comprobar que la sección de checks muestra `e2e-smoke` y `k6-smoke`.
- Confirmar que el botón de merge queda bloqueado si cualquiera falla o está pendiente.
- Confirmar que un push nuevo al PR cancela la ejecución anterior (concurrency del workflow) y deja los checks actualizados.
- Un cambio posterior en `lugotfcx` debe exigir actualizar la rama del PR si está activada la regla de “up to date”.

## Notas
- Si la organización usa **Rulesets** en lugar de branch protection clásica, crear un ruleset dirigido a `lugotfcx` con *Require status checks to pass* y añadir los mismos dos checks; la lógica es equivalente.
- Para que el `schedule` de K6 y `workflow_dispatch` funcionen, la rama por defecto del repositorio debe ser `lugotfcx` (Settings → General → Default branch). El cron de `K6 Nightly Load` lee el workflow de la rama por defecto.
