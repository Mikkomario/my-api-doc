# MyApiDoc - Version history

## v1.0.1
Bugfixes for the initial release
### Status
- Development started 24.12.2026
- Released 24.12.2026
### Bugfixes
- Fixed the DB structure document and its generation; The previous version contained a column `documented_scope_id` 
  where code expected `scope_id`.
- Fixed a bug that caused all method implementation calls to bypass authorization checks.

## v1.0
First application version. Includes both the console and the API.
### Status
- Released 23.12.2026
### Other
- Note: Code references to v0.2 point to this version