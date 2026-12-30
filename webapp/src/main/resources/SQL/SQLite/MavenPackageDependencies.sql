WITH
    "CTE__INITIAL"                                                              AS (
        SELECT DISTINCT
              "o"."OrganizationName"                                            AS "OrganizationName"
            , "p"."ProductName"                                                 AS "ProductName"
            , "p"."ProductJsonDetails"                                          AS "ProductJsonDetails"
            , JSON_EXTRACT("p"."ProductJsonDetails", '$.parentArtifactId')      AS "ProductParentArtifactId"
            , JSON_EXTRACT("p"."ProductJsonDetails", '$.artifactId')            AS "ProtuctArtifactId"
            , "p"."MavenCentralGroupUrl"                                        AS "MavenCentralGroupUrl"
            , "pb"."BranchName"                                                 AS "BranchName"
            , "pb"."ProductId"                                                  AS "ProductId"
            , "pb"."BranchId"                                                   AS "BranchId"
            , "pb"."ReleasesUrl"                                                AS "ReleasesUrl"
            , FIRST_VALUE("bv"."VersionId") OVER
                (PARTITION BY
                      "o"."OrganizationName"
                    , "p"."ProductName"
                    , "pb"."BranchName"
                ORDER BY
                      "bv"."ReleaseDate" DESC
                    , "bv"."VersionId" DESC)                                    AS "Latest VersionId"
        FROM
            "organization"                                                      AS "o"
            INNER JOIN "organization_product"                                   AS "op"   ON
                "o"."OrganizationId"  = "op"."OrganizationId"
            INNER JOIN "product"                                                AS "p"    ON
                "op"."ProductId"      = "p"."ProductId"
            INNER JOIN "product_branch"                                         AS "pb"   ON
                "p"."ProductId"       = "pb"."ProductId"
            INNER JOIN "branch_versions"                                        AS "bv"   ON
                "pb"."BranchId"       = "bv"."BranchId"
        WHERE
                "pb"."BranchStatus"         IN ('Active', 'Innovation', 'LTS')
            AND "p"."MavenCentralGroupUrl"  IS NOT NULL
            AND "p"."MavenPackageName"      %s
    )
SELECT
      "ci"."ProductId"                                                  AS "ProductId"
    , "ci"."BranchId"                                                   AS "BranchId"
    , "bv"."VersionId"                                                  AS "VersionId"
    , "bv"."VersionCode"                                                AS "VersionCode"
    , "ci"."MavenCentralGroupUrl"                                       AS "MavenCentralGroupUrl"
    , "ci"."MavenCentralGroupUrl"
        || "ci"."ProductParentArtifactId"
        || "/" || "bv"."VersionCode"
        || "/" || "ci"."ProductParentArtifactId"
        || "-" || "bv"."VersionCode" || ".pom"                          AS "Latest version Parent Project Object Model URL"
    , "ci"."ProductParentArtifactId"
        || "-" || "bv"."VersionCode" || ".pom"                          AS "Parent Project Object Model Name"
    , "ci"."ReleasesUrl"
        || "bv"."VersionCode"
        || "/" || "ci"."ProtuctArtifactId"
        || "-" || "bv"."VersionCode" || ".pom"                          AS "Latest version Project Object Model URL"
    , "ci"."ProtuctArtifactId"
        || "-" || "bv"."VersionCode" || ".pom"                          AS "Project Object Model Name"
FROM
    "CTE__INITIAL"                                                      AS "ci"
    INNER JOIN "branch_versions"                                        AS "bv"   ON
            "ci"."BranchId"              = "bv"."BranchId"
        AND "ci"."Latest VersionId"      = "bv"."VersionId";
