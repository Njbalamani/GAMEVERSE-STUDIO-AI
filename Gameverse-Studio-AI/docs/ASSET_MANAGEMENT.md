# Asset Management

Upload: multipart POST to `/api/projects/{id}/assets` with `file,name,type,description,tags,notes`. Limits: 64MB/file, 80MB/request. Accepted types are MODEL_3D, TEXTURE, ANIMATION, AUDIO, MUSIC, VIDEO, OTHER; review before production use.

Processing: backend computes SHA-256, stores binary under a generated key in `storage/assets`, creates an immutable `asset_version`, and records uploader. Review transitions DRAFT -> IN_REVIEW -> APPROVED/REJECTED with notes. New versions can be uploaded without replacing earlier ones.

Discovery: filter by type/name/tag and semantic TF-IDF search via the AI engine. Content download is authenticated; the UI fetches a blob with the bearer token.

Safety: client-supplied filenames never determine storage paths; no script execution; no untrusted remote asset fetching. GLB import happens client-side locally.