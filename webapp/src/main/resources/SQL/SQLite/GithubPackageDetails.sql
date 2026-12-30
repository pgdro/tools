WITH
    "CTE__INITIAL"                                                              AS (
        SELECT DISTINCT
              "o"."OrganizationName"                                            AS "OrganizationName"
            , "p"."ProductName"                                                 AS "ProductName"
            , "p"."ProductJsonDetails"                                          AS "ProductJsonDetails"
            , "p"."GitHubUrl"                                                   AS "GitHubUrl"
            , "p"."GitHubPackageName"                                           AS "GitHubPackageName"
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
            AND "p"."GitHubUrl"             IS NOT NULL
            AND "p"."GitHubPackageName"     %s
    ),
    "CTE__FINAL"                                                                AS (
        SELECT
              "ci"."OrganizationName"                                           AS "OrganizationName"
            , "ci"."ProductName"                                                AS "ProductName"
            , "ci"."BranchName"                                                 AS "BranchName"
            , "ci"."ProductId"                                                  AS "ProductId"
            , "ci"."ProductJsonDetails"                                         AS "ProductJsonDetails"
            , "ci"."GitHubUrl"                                                  AS "GitHubUrl"
            , "ci"."GitHubPackageName"                                          AS "GitHubPackageName"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.owner')                AS "ProductOwner"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.repository')           AS "ProductRepository"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.kit')                  AS "ProductKit"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.packaging')            AS "ProductPackaging"
            , "ci"."BranchId"                                                   AS "BranchId"
            , "bv"."VersionId"                                                  AS "VersionId"
            , "bv"."VersionCode"                                                AS "Latest release version"
            , "bv"."ReleaseDate"
                || CASE
                    WHEN LENGTH("bv"."ReleaseDate") = 10 THEN
                        ' 12:00'
                    WHEN LENGTH("bv"."ReleaseDate") = 16 THEN
                        ':00'
                    ELSE
                        ''
                    END                                                         AS "Latest release date"
        FROM
            "CTE__INITIAL"                                                      AS "ci"
            INNER JOIN "branch_versions"                                        AS "bv"   ON
                    "ci"."BranchId"              = "bv"."BranchId"
                AND "ci"."Latest VersionId"      = "bv"."VersionId"
    ),
    "CTE__Constants"                                                            AS (
        SELECT
              'InstalledIdentifier'                                             AS "Installed_Id"
            , 'Kit'                                                             AS "Kit"
    ),
    "CTE__Files"                                                                AS (
        SELECT
              "fv"."VersionId"                                                  AS "VersionId"
            , TRIM(
                GROUP_CONCAT(
                    IIF("fv"."FileType" = "cc"."Installed_Id"
                        , "fl"."FileName", '')), ',')                           AS "File Installed Name"
            , TRIM(
                GROUP_CONCAT(
                    IIF("fv"."FileType" = "cc"."Installed_Id"
                        , "fl"."FileId", '')), ',')                             AS "File Installed Id"
        FROM
            "file_version"                                                      AS "fv"
            INNER JOIN "file_list"                                              AS "fl"    ON
                "fv"."FileId" = "fl"."FileId"
            INNER JOIN "CTE__Constants"                                         AS "cc"    ON
                1 = 1
        WHERE
            "fv"."FileType" = "cc"."Installed_Id"
        GROUP BY
            "fv"."VersionId"
    )
SELECT
      "cf".*
    , "ci"."File Installed Name"
    , "ci"."File Installed Id"
FROM
    "CTE__FINAL"                                                                AS "cf"
    INNER JOIN "CTE__Files"                                                     AS "ci"     ON
        "cf"."VersionId"  = "ci"."VersionId"
WHERE
        "cf"."ProductPackaging" = 'releases'
    AND "cf"."ProductKit"       IS NOT NULL;
