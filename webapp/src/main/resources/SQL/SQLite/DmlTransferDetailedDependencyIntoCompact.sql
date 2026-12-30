INSERT INTO dependency_compact (MainVersionId, DependentVersionId, DependencyType)
SELECT
      abv.VersionId AS MainVersionId
    , dbv.VersionId AS DependentVersionId
    , dd.DependencyType
FROM
    dependency_detailed AS dd
    INNER JOIN product AS ap ON
            dd.ApplicationGroupId = JSON_EXTRACT(ap.ProductJsonDetails, '$.groupId')
        AND dd.ApplicationArtifactId = JSON_EXTRACT(ap.ProductJsonDetails, '$.artifactId')
    INNER JOIN product_branch AS apb ON
        ap.ProductId = apb.ProductId
    INNER JOIN branch_versions AS abv on
            apb.BranchId = abv.BranchId
        AND dd.ApplicationVersion = abv.VersionCode
    INNER JOIN product AS dp ON
            dd.GroupId = JSON_EXTRACT(dp.ProductJsonDetails, '$.groupId')
        AND dd.ArtifactId = JSON_EXTRACT(dp.ProductJsonDetails, '$.artifactId')
    INNER JOIN product_branch AS dpb ON
        dp.ProductId = dpb.ProductId
    INNER JOIN branch_versions AS dbv on
        dpb.BranchId = dbv.BranchId
        AND dd.Version = dbv.VersionCode
    LEFT JOIN dependency_compact AS dc ON
            abv.VersionId = dc.MainVersionId
        AND dbv.VersionId = dc.DependentVersionId
WHERE
    dc.MainVersionId IS NULL
ORDER BY
      dd.ApplicationGroupId
    , dd.ApplicationArtifactId
    , dd.ApplicationVersion
    , dd.GroupId
    , dd.ArtifactId