WITH
    "CTE__INITIAL"                                                              AS (
        SELECT DISTINCT
              "o"."OrganizationName"                                            AS "OrganizationName"
            , "p"."ProductName"                                                 AS "ProductName"
            , "p"."ProfileId"                                                   AS "ProfileId"
            , "p"."MavenPackageName"                                            AS "MavenPackageName"
            , "p"."GitHubUrl"                                                   AS "GitHubUrl"
            , "pb"."BranchName"                                                 AS "BranchName"
            , "o"."OrganizationId"                                              AS "OrganizationId"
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
            , CURRENT_TIMESTAMP                                                 AS "NOW_UTC"
            , DATETIME(CURRENT_TIMESTAMP, 'localtime')                          AS "NOW_LOCAL"
        FROM
            "organization"                                                      AS "o"
            INNER JOIN "organization_product"                                   AS "op"   ON
                "o"."OrganizationId"  = "op"."OrganizationId"
            INNER JOIN "product"                                                AS "p"    ON
                "op"."ProductId"      = "p"."ProductId"
            INNER JOIN "product_branch"                                         AS "pb"   ON
                "p"."ProductId"       = "pb"."ProductId"
            LEFT JOIN "branch_versions"                                         AS "bv"   ON
                "pb"."BranchId"       = "bv"."BranchId"
        WHERE
            "pb"."BranchStatus" IN ('Active', 'Innovation', 'LTS')
    ),
    "CTE__FINAL"                                                                AS (
        SELECT
              "ci"."OrganizationName"                                           AS "OrganizationName"
            , "ci"."ProductName"                                                AS "ProductName"
            , "ci"."MavenPackageName"                                           AS "MavenPackageName"
            , "ci"."GitHubUrl"                                                  AS "GitHubUrl"
            , "ci"."BranchName"                                                 AS "BranchName"
            , "ci"."OrganizationId"                                             AS "OrganizationId"
            , "ci"."ProductId"                                                  AS "ProductId"
            , "ci"."BranchId"                                                   AS "BranchId"
            , "ci"."ReleasesUrl"                                                AS "ReleasesUrl"
            , "bv"."VersionCode"                                                AS "Latest release version"
            , "bv"."ReleaseDate"
                || IF(LENGTH("bv"."ReleaseDate") = 10, ' 12:00', '')            AS "Latest release date"
            , SUBSTR(
                TIMEDIFF("ci"."NOW_UTC"
                    , "bv"."ReleaseDate"
                        || CASE
                            WHEN LENGTH("bv"."ReleaseDate") = 10 THEN
                                ' 12:00:00'
                            WHEN LENGTH("bv"."ReleaseDate") = 16 THEN
                                ':00'
                            ELSE
                                ''
                            END)
                , 0, 18)                                                        AS "Latest release aging full"
            , (JulianDay(date())
                - JulianDay(SUBSTR("bv"."ReleaseDate", 0, 12)))                 AS "Latest release aging days"
            , "bv"."VersionId"                                                  AS "VersionId"
            , IFNULL("pl"."ProfileName", '#')                                   AS "Profile Name"
            , IFNULL("pl"."ProfileId", 999)                                     AS "ProfileId"
        FROM
            "CTE__INITIAL"                                                      AS "ci"
            INNER JOIN "branch_versions"                                        AS "bv"   ON
                    "ci"."BranchId"              = "bv"."BranchId"
                AND "ci"."Latest VersionId"      = "bv"."VersionId"
            LEFT JOIN "profile_list"                                            AS "pl"   ON
                "ci"."ProfileId"                 = "pl"."ProfileId"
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
                    IIF("fv"."FileType" = "cc"."Kit"
                        , '<a href="' || "fl"."DownloadingUrl"
                            || IF(SUBSTR("fl"."DownloadingUrl", -1) = '/', '', '/')
                            || "fl"."FileName"
                            || '" target="_blank">'
                            || "fl"."FileName"
                            || '</a>', '')), ',')                               AS "File Kit Name"
            , TRIM(
                GROUP_CONCAT(
                    IIF("fv"."FileType" = "cc"."Installed_Id"
                        , "fl"."FileId", '')), ',')                             AS "File Installed Id"
            , TRIM(
                GROUP_CONCAT(
                    IIF("fv"."FileType" = "cc"."Kit"
                        , "fl"."FileId", '')), ',')                             AS "File Kit Id"
        FROM
            "file_version"                                                      AS "fv"
            INNER JOIN "file_list"                                              AS "fl"    ON
                "fv"."FileId" = "fl"."FileId"
            INNER JOIN "CTE__Constants"                                         AS "cc"    ON
                1 = 1
        WHERE
            "fv"."FileType"  IN ("cc"."Installed_Id", "cc"."Kit")
        GROUP BY
            "fv"."VersionId"
    )
SELECT
      "cf"."OrganizationName"
    , "cf"."ProductName"
    , "cf"."MavenPackageName"
    , "cf"."GitHubUrl"
    , "cf"."BranchName"
    , "cf"."OrganizationId"
    , "cf"."ProductId"
    , "cf"."BranchId"
    , "cf"."ReleasesUrl"
    , "cf"."Latest release version"
    , "cf"."Latest release date"
    , "cf"."Latest release aging days"
    , "cf"."Latest release aging full"
    , "cf"."ProfileId"
    , "cf"."Profile Name"
    , "cf"."VersionId"
    , "ci"."File Installed Name"
    , "ci"."File Installed Id"
    , "ci"."File Kit Name"
    , "ci"."File Kit Id"
FROM
    "CTE__FINAL"                                                                AS "cf"
    INNER JOIN "CTE__Files"                                                     AS "ci"     ON
        "cf"."VersionId"  = "ci"."VersionId"
ORDER BY
      "cf"."Profile Name"
    , "cf"."OrganizationName"
    , "cf"."ProductName"
    , "cf"."BranchName";
