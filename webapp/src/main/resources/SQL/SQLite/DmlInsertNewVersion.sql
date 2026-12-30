INSERT INTO "branch_versions" ("BranchId", "VersionCode", "ReleaseDate")
VALUES(%d, '%s', '%s')
ON CONFLICT ("BranchId", "VersionCode") DO NOTHING;
