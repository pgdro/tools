WITH
    "CTE__Organization_Product_Branch"                                                              AS (
        SELECT DISTINCT
              "o"."OrganizationName"                                                                AS "OrganizationName"
            , "p"."ProductName"                                                                     AS "ProductName"
            , "p"."ProfileId"                                                                       AS "ProfileId"
            , "p"."ProductJsonDetails"                                                              AS "ProductJsonDetails"
            , "p"."GitHubUrl"                                                                       AS "GitHubUrl"
            , "p"."GitHubPackageName"                                                               AS "GitHubPackageName"
            , "p"."MavenCentralGroupUrl"                                                            AS "MavenCentralGroupUrl"
            , "p"."MavenPackageName"                                                                AS "MavenPackageName"
            , "p"."GitHubUrl"                                                                       AS "GitHubUrl"
            , IFNULL("pl"."ProfileName", '#')                                                       AS "Profile Name"
            , "pb"."BranchName"                                                                     AS "BranchName"
            , "o"."OrganizationId"                                                                  AS "OrganizationId"
            , "pb"."ProductId"                                                                      AS "ProductId"
            , "pb"."BranchId"                                                                       AS "BranchId"
            , "pb"."ReleasesUrl"                                                                    AS "ReleasesUrl"
            , FIRST_VALUE("bv"."VersionId") OVER
                (PARTITION BY
                      "o"."OrganizationName"
                    , "p"."ProductName"
                    , "pb"."BranchName"
                ORDER BY
                      "bv"."ReleaseDate" DESC
                    , "bv"."VersionId" DESC)                                                        AS "Latest VersionId"
            , CURRENT_TIMESTAMP                                                                     AS "NOW_UTC"
            --, DATETIME(CURRENT_TIMESTAMP, 'localtime')                                              AS "NOW_LOCAL"
        FROM
            "organization"                                                                          AS "o"
            INNER JOIN "organization_product"                                                       AS "op"   ON
                "o"."OrganizationId"  = "op"."OrganizationId"
            INNER JOIN "product"                                                                    AS "p"    ON
                "op"."ProductId"      = "p"."ProductId"
            INNER JOIN "product_branch"                                                             AS "pb"   ON
                "p"."ProductId"       = "pb"."ProductId"
            LEFT JOIN "profile_list"                                                                AS "pl"   ON
                "p"."ProfileId"       = "pl"."ProfileId"
            LEFT JOIN "branch_versions"                                                             AS "bv"   ON
                "pb"."BranchId"       = "bv"."BranchId"
        WHERE
            "pb"."BranchStatus" IN ('Active', 'Innovation', 'LTS')%s
    ),
    "CTE__Latest_Version"                                                                           AS (
        SELECT
              "ci".*
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.artifactId')                               AS "ProductArtifactId"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.defaultChecksumAlgorithm')                 AS "ProductDefaultChecksumAlgorithm"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.kit')                                      AS "ProductKit"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.mavenMetadataLastModifiedUtc')             AS "ProductLastModifiedUtc"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.onlyStable')                               AS "ProductOnlyStable"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.owner')                                    AS "ProductOwner"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.groupId')
                || ':'
                || JSON_EXTRACT("ci"."ProductJsonDetails", '$.artifactId')                          AS "ProductPackage"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.packaging')                                AS "ProductPackaging"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.parentArtifactId')                         AS "ProductParentArtifactId"
            , JSON_EXTRACT("ci"."ProductJsonDetails", '$.repository')                               AS "ProductRepository"
            , "bv"."VersionId"                                                                      AS "VersionId"
            , "bv"."VersionCode"                                                                    AS "VersionCode"
            , "bv"."VersionCode"                                                                    AS "Latest release version"
            , "bv"."ReleaseDate"
                || CASE
                    WHEN LENGTH("bv"."ReleaseDate") = 10 THEN
                        ' 12:00'
                    WHEN LENGTH("bv"."ReleaseDate") = 16 THEN
                        ':00'
                    ELSE
                        ''
                    END                                                                             AS "Latest release date"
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
                , 0, 18)                                                                            AS "Latest release aging full"
            , (JulianDay(date()) - JulianDay(SUBSTR("bv"."ReleaseDate", 0, 12)))                    AS "Latest release aging days"
        FROM
            "CTE__Organization_Product_Branch"                                                      AS "ci"
            INNER JOIN "branch_versions"                                                            AS "bv"   ON
                    "ci"."BranchId"              = "bv"."BranchId"
                AND "ci"."Latest VersionId"      = "bv"."VersionId"
    ),
    "CTE__Constants_File_Type"                                                                      AS (
        SELECT
              'InstalledIdentifier'                                                                 AS "Installed_Id"
            , 'Kit'                                                                                 AS "Kit"
    ),
    "CTE__Files"                                                                                    AS (
        SELECT
              "fv"."VersionId"                                                                      AS "VersionId"
            , TRIM(
                GROUP_CONCAT(
                    IIF("fv"."FileType" = "cc"."Installed_Id", "fl"."FileName", '')), ',')          AS "File Installed Name"
            , TRIM(
                GROUP_CONCAT(
                    IIF("fv"."FileType" = "cc"."Kit"
                        , '<a href="' || "fl"."DownloadingUrl"
                            || IF(SUBSTR("fl"."DownloadingUrl", -1) = '/', '', '/')
                            || "fl"."FileName"
                            || '" target="_blank">'
                            || "fl"."FileName"
                            || '</a>', '')), ',')                                                   AS "File Kit Name"
            , TRIM(
                GROUP_CONCAT(
                    IIF("fv"."FileType" = "cc"."Installed_Id", "fl"."FileId", '')), ',')            AS "File Installed Id"
            , TRIM(
                GROUP_CONCAT(
                    IIF("fv"."FileType" = "cc"."Kit", "fl"."FileId", '')), ',')                     AS "File Kit Id"
        FROM
            "file_version"                                                                          AS "fv"
            INNER JOIN "file_list"                                                                  AS "fl"    ON
                "fv"."FileId" = "fl"."FileId"
            INNER JOIN "CTE__Constants_File_Type"                                                   AS "cc"    ON
                1 = 1
        WHERE
            "fv"."FileType" IN ("cc"."Installed_Id", "cc"."Kit")
        GROUP BY
            "fv"."VersionId"
    ),
    "CTE__Constants_Maven_Conventions"                                                              AS (
        SELECT
              '/'                                                                                   AS "SymbolDivision"
            , '-'                                                                                   AS "SymbolMinus"
            , '.pom'                                                                                AS "ExtensionProjectObjectModel"
    )
SELECT
      "ci".*
    , "ci"."MavenCentralGroupUrl"                                                                   AS "MavenCentralGroupUrl"
    , "ci"."MavenCentralGroupUrl"
        || "ci"."ProductParentArtifactId"
        || "ccmc"."SymbolDivision" || "ci"."VersionCode"
        || "ccmc"."SymbolDivision" || "ci"."ProductParentArtifactId"
        || "ccmc"."SymbolMinus" || "ci"."VersionCode"
        || "ccmc"."ExtensionProjectObjectModel"                                                     AS "Latest version Parent Project Object Model URL"
    , "ci"."ProductParentArtifactId"
        || "ccmc"."SymbolMinus" || "ci"."VersionCode"
        || "ccmc"."ExtensionProjectObjectModel"                                                     AS "Parent Project Object Model Name"
    , "ci"."ReleasesUrl"
        || "ci"."VersionCode"
        || "ccmc"."SymbolDivision" || "ci"."ProductArtifactId"
        || "ccmc"."SymbolMinus" || "ci"."VersionCode"
        || "ccmc"."ExtensionProjectObjectModel"                                                     AS "Latest version Project Object Model URL"
    , "ci"."ProductArtifactId"
        || "ccmc"."SymbolMinus" || "ci"."VersionCode"
        || "ccmc"."ExtensionProjectObjectModel"                                                     AS "Project Object Model Name"
    , "cf"."File Installed Name"                                                                    AS "File Installed Name"
    , "cf"."File Installed Id"                                                                      AS "File Installed Id"
    , "cf"."File Kit Name"                                                                          AS "File Kit Name"
    , "cf"."File Kit Id"                                                                            AS "File Kit Id"
FROM
    "CTE__Latest_Version"                                                                           AS "ci"
    INNER JOIN "CTE__Files"                                                                         AS "cf"     ON
        "ci"."VersionId"  = "cf"."VersionId"
    INNER JOIN "CTE__Constants_Maven_Conventions"                                                   AS "ccmc"   ON
        1 = 1
ORDER BY
      "ci"."Profile Name"
    , "ci"."OrganizationName"
    , "ci"."ProductName"
    , "ci"."BranchName";
