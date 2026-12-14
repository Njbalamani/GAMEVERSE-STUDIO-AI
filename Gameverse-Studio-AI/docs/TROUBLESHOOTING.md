# Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `illegal character '\ufeff'` from javac | UTF-8 BOM in Java source | Rewrite file with UTF-8 without BOM |
| Login 401 | wrong demo password or missing usernameOrEmail field | admin@gameverse.studio / Admin@12345; use usernameOrEmail |
| Issued JWT too short / 41-char engine rejected | old target_engine varchar(40) | entity/database length 160; regenerate schema |
| Release risk 400 | null `notes` sent to AI service | send `{"notes":""}` |
| Readiness INSUFFICIENT_DATA | no test executions recorded (correct behavior) | record real executions via QA & Crash Lab |
| AI health available:false | backend AI_BASE_URL wrong or AI engine down | start uvicorn on 8001 and set AI_BASE_URL |
| Blank 3D viewport | WebGL disabled / R3F error | enable hardware acceleration; check browser console |
| GLB import fails | unsupported/corrupt file | validate GLB locally; no remote untrusted URLs |
| npm command blocked | PowerShell execution policy | use `npm.cmd` |
| Docker compose up fails | daemon unavailable | verify with `docker compose config`; start Docker daemon |
| PostgreSQL startup fails | Flyway/schema mismatch | use V1__init.sql, `ddl-auto=validate`, check target_engine length |
| CORS error in browser | origin not in allowlist | set CORS_ORIGINS to include dev URL |