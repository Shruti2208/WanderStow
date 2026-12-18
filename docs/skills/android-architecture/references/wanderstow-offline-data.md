# WanderStow offline data

- Persist local trip edits in Room and expose observable reads. Preserve existing trips when adding schema changes and test migrations with an older database.
- Store region archives and media in app-managed storage. Keep their references and metadata in Room. Use stable IDs, validate files before marking them available, and clean up unreferenced files after partial failures.
- Track availability, fetch time, and freshness for each downloaded component. Retry safely, leave usable data visible during refresh, and retain the previous version until its replacement is verified.
- When adding backup and restore, version the backup format and validate the complete import before replacing user data. Cover backward compatibility and recovery if an import is interrupted.
