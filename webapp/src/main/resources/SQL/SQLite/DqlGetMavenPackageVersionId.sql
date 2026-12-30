SELECT
    "VersionId"
FROM
    "branch_versions"
WHERE
        "BranchId"    = '%s'
    AND "VersionCode" = '%s';
