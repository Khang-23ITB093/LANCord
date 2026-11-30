# Project skills

`SKILLS_HOME`: **env:SKILLS_HOME** (thư viện: `skills-repo`, commit `30ad229`)
Hosts: DeepSeek Harness · Antigravity · Claude Code (+ Cursor/Codex đọc `.agents/skills/`)
Budget: 6 / 10 daily skills

| Skill | Tier | Vì sao (bằng chứng trong repo) | Nguồn | License | Cài ngày | Paths |
|---|---|---|---|---|---|---|
| `codegraph` | daily | Phân tích symbol/caller/callee/impact 4.477 nodes, tiết kiệm token, chống trùng lặp code và xác định blast radius | colbymchenry/codegraph (v1.6.4) | MIT | 2026-11-25 | `.agents/skills`, `.claude/skills` |
| `living-docs-governance` | daily | `PROGRESS.md` tick `[x]` vẫn nằm trong "còn lại"; `SYSTEM_ARCHITECTURE.md` nói 28 type (thật 35) — docs đã lệch code | AI-Skills/skills-repo `_external/04-engineering-workflow` @30ad229 | MIT | 2026-11-04 | `.agents/skills`, `.claude/skills` |
| `architecture-decision-records` | daily | Chưa có ADR nào; đổi protocol/DB (§2 charter) bắt buộc ghi quyết định trước khi sửa | AI-Skills/skills-repo `_external/04-engineering-workflow` @30ad229 | MIT | 2026-11-04 | `.agents/skills`, `.claude/skills` |
| `change-impact` | daily | 35 `MessageType` × server + client + `docs/flows` → mọi đổi protocol là cross-module | AI-Skills/skills-repo `_external/04-engineering-workflow` @30ad229 | MIT | 2026-11-04 | `.agents/skills`, `.claude/skills` |
| `security-review` | daily | 4 lỗi bảo mật thật: `passwordHash` broadcast, upload không lọc `../`, không guard `user == null`, không giới hạn chunk | AI-Skills/skills-repo `_external/05-security-compliance` @30ad229 | MIT | 2026-11-04 | `.agents/skills`, `.claude/skills` |
| `mysql-patterns` | daily | 1 `Connection` static cho 50 thread; `MessageRepo.getChatHistory` không `LIMIT`; `schema.sql` không index ngoài PK/FK | AI-Skills/skills-repo `_external/08-languages-frameworks` @30ad229 | MIT | 2026-11-04 | `.agents/skills`, `.claude/skills` |

## Library — có sẵn ở global, không cài vào project

`mistake-memory` · `orimise-deep-planning` (đã dùng 2026-11-04 để cross-review audit) · `multi-model-orchestration` · `git-clean-workflow` · `project-charter`

## Đã xét và loại

| Skill | Lý do loại |
|---|---|
| `java-coding-standards` | Viết cho Spring Boot/Quarkus — `pom.xml` không có cả hai |
| `coding-standards` | Trùng `.agents/rules/20-code-standards.md` của project |
| `docs-governance` | Router trùng `living-docs-governance` |
| `codebase-onboarding` | Charter đã làm đúng việc đó |
| `error-handling` | Chỉ áp cho TypeScript/Python/Go; project là Java |
| `verification-loop` | Đòi lint + coverage không tồn tại; project dùng kịch bản tay |
| `tdd-workflow` | Frontmatter có `argument-hint` (không portable) + 583 dòng + chưa có `src/test` |
| `windows-desktop-e2e` | Chỉ WPF/WinForms/Win32/Qt; JavaFX cần Java Access Bridge, rủi ro cao |
| `contract-first` | OpenAPI/Protobuf codegen quá nặng cho JSON tự chế |
| `latency-critical-systems` | Theo dõi p95 — quá mức cho đồ án |
| `network-interface-health` | Counter router/switch, không phải multicast của app |
| `module-regression` | Trùng `60-verify-protocol` |

## Ghi chú

Skill vendored **không commit** (xem `.gitignore`). Clone mới: cài lại từ `.agents/skills.manifest.json`. Không sửa skill tại chỗ — sửa ở thư viện rồi copy lại.
