package com.sweetk.iitp.api.repository.poi.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.sweetk.iitp.api.config.DistanceCalculationConfig;
import com.sweetk.iitp.api.dto.internal.PoiPageResult;
import com.sweetk.iitp.api.dto.poi.MvPoi;
import com.sweetk.iitp.api.dto.poi.MvPoiLocation;
import com.sweetk.iitp.api.util.RepositoryUtils;
import com.sweetk.iitp.api.util.SqlParams;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class MvPoiRepositoryImpl implements MvPoiRepositoryCustom {

    private static final Logger log = LoggerFactory.getLogger(MvPoiRepositoryImpl.class);

    private final JPAQueryFactory queryFactory;
    private final ObjectMapper objectMapper;
    private final DistanceCalculationConfig distanceConfig;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private DataSource dataSource;


    private static final String SQL_MV_CATEGORY_COL = "search_filter_json->'search_filter'";
    private static final String SQL_MV_ORDER_BY = " ORDER BY title ";
    private static final String SQL_ORDER_BY_DISTANCE = " ORDER BY distance ";

    private static final String SQL_MV_BASE_COLUMNS = "poi_id, language_code, title, summary, basic_info, " +
                                                        "address_code, address_road, address_detail, latitude, longitude, " +
                                                        "detail_json, search_filter_json";

    private static final String SQL_MV_TOT_CNT_COLUMN =  " COUNT(*) OVER() AS total_count ";

    private static final String SQL_MV_BASE_FROM = " FROM mv_poi WHERE is_published = 'Y' AND is_deleted = 'N' ";

    private static final String SQL_MV_DTO_QUERY = "SELECT " + SQL_MV_BASE_COLUMNS + " " +
                                SQL_MV_BASE_FROM;


    private static final String SQL_MV_DTO_QUERY_WITH_COUNT = "SELECT " + SQL_MV_BASE_COLUMNS + ", " +
                                SQL_MV_TOT_CNT_COLUMN +
                                SQL_MV_BASE_FROM;


    // 위치 검색용 기본 쿼리 (거리 계산 포함)
    private final String SQL_MV_LOCATION_QUERY;
    private final String SQL_MV_LOCATION_QUERY_WITH_COUNT;

    public MvPoiRepositoryImpl(JPAQueryFactory queryFactory, DistanceCalculationConfig distanceConfig) {
        this.queryFactory = queryFactory;
        this.distanceConfig = distanceConfig;
        this.objectMapper = new ObjectMapper();
        
        // 기본 위치 검색 쿼리 생성
        this.SQL_MV_LOCATION_QUERY = "SELECT " + SQL_MV_BASE_COLUMNS + ", " +
                            distanceConfig.getDistanceCalculationSql() + " AS distance " +
                            SQL_MV_BASE_FROM;

        this.SQL_MV_LOCATION_QUERY_WITH_COUNT = "SELECT " + SQL_MV_BASE_COLUMNS + ", " +
                        distanceConfig.getDistanceCalculationSql() + " AS distance, " +
                        SQL_MV_TOT_CNT_COLUMN +
                        SQL_MV_BASE_FROM;
    }

    public Optional<MvPoi> findByIdWithPublished(Long poiId) {
        StringBuilder sql = new StringBuilder(SQL_MV_DTO_QUERY).append(" AND poi_id = ? ");

        log.debug("[MvPoi] ID별 조회 쿼리: {}", sql);

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            ps.setLong(1, poiId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    MvPoi poi = setMvPoi(rs);
                    return Optional.of(poi);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            log.error("[MvPoi] ID별 조회 쿼리 실행 중 오류 발생", e);
            throw new RuntimeException("Database query failed", e);
        }
    }


    public List<MvPoi> findAllPublished() {
        StringBuilder sql = new StringBuilder(SQL_MV_DTO_QUERY).append(SQL_MV_ORDER_BY);
        log.debug("[MvPoi] 전체 조회 쿼리: {}", sql);

        List<MvPoi> entityList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MvPoi poi = setMvPoi(rs);
                    entityList.add(poi);
                }
            }
        } catch (SQLException e) {
            log.error("[MvPoi] 전체 조회 쿼리 실행 중 오류 발생", e);
            throw new RuntimeException("Database query failed", e);
        }
        return entityList;
    }

    public PoiPageResult findAllWithPagingCount(int offset, int size) {
        StringBuilder sql = new StringBuilder(SQL_MV_DTO_QUERY_WITH_COUNT).append(SQL_MV_ORDER_BY);
        sql = RepositoryUtils.addQueryOffset(sql, offset, size);
        log.debug("[MvPoi] 전체 조회 쿼리(with count): {}", sql);

        long totalCount = 0L;
        List<MvPoi> entityList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (totalCount == 0) {
                        totalCount = rs.getLong("total_count");
                    }

                    MvPoi poi = setMvPoi(rs);
                    entityList.add(poi);
                }
            }
        } catch (SQLException e) {
            log.error("[MvPoi] 전체 조회 쿼리(with count) 실행 중 오류 발생", e);
            throw new RuntimeException("Database query failed", e);
        }
        return new PoiPageResult(entityList, totalCount);
    }


    public List<MvPoi> findByCategoryType(String categoryType) {
        SqlParams params = new SqlParams();
        StringBuilder sql = new StringBuilder(SQL_MV_DTO_QUERY)
                .append(" AND ")
                .append(categoryCondition(categoryType, params))
                .append(SQL_MV_ORDER_BY);

        log.debug("[MvPoi] 카테고리별 조회 쿼리: {}", sql);

        List<MvPoi> entityList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = params.prepare(conn, sql.toString(), 1)) {

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MvPoi poi = setMvPoi(rs);
                    entityList.add(poi);
                }
            }
        } catch (SQLException e) {
            log.error("[MvPoi] 카테고리별 조회 쿼리 실행 중 오류 발생", e);
            throw new RuntimeException("Database query failed", e);
        }
        return entityList;
    }



    public PoiPageResult findByCategoryTypeWithPagingCount(String categoryType, int offset, int size) {
        SqlParams params = new SqlParams();
        StringBuilder sql = new StringBuilder(SQL_MV_DTO_QUERY_WITH_COUNT)
                .append(" AND ")
                .append(categoryCondition(categoryType, params))
                .append(SQL_MV_ORDER_BY);
        sql = RepositoryUtils.addQueryOffset(sql, offset, size);

        log.debug("[MvPoi] 카테고리별(with count) 조회 쿼리: {}", sql);

        List<MvPoi> entityList = new ArrayList<>();
        long totalCount = 0L;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = params.prepare(conn, sql.toString(), 1)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (totalCount == 0) {
                        totalCount = rs.getLong("total_count");
                    }
                    MvPoi poi = setMvPoi(rs);
                    entityList.add(poi);
                }
            }
        } catch (SQLException e) {
            log.error("[MvPoi] 카테고리별(with count) 조회 쿼리 실행 중 오류 발생", e);
            throw new RuntimeException("Database query failed", e);
        }
        return new PoiPageResult(entityList, totalCount);
    }



    public List<MvPoi> findByCategoryAndSubCate(
            String category, String subCate, String name
    ) {
        SqlParams params = new SqlParams();
        StringBuilder sql = getQueryFindByCategorySubCate(SQL_MV_DTO_QUERY_WITH_COUNT, category, subCate, name, params);

        log.debug("[MvPoi] 카테고리 검색 실행 쿼리: {}", sql);

        List<MvPoi> entityList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = params.prepare(conn, sql.toString(), 1)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MvPoi poi = setMvPoi(rs);
                    entityList.add(poi);
                }
            }
        } catch (SQLException e) {
            log.error("[MvPoi] 카테고리 검색 쿼리 실행 중 오류 발생", e);
            throw new RuntimeException("Database query failed", e);
        }
        return entityList;
    }


    public PoiPageResult findByCategoryAndSubCateWithPagingCount(
            String category, String subCate, String name, int offset, int size
    ) {
        SqlParams params = new SqlParams();
        StringBuilder sql = getQueryFindByCategorySubCate(SQL_MV_DTO_QUERY_WITH_COUNT, category, subCate, name, params);
        sql = RepositoryUtils.addQueryOffset(sql, offset, size);

        log.debug("[MvPoi] 카테고리 검색(with count) 실행 쿼리: {}", sql);

        List<MvPoi> entityList = new ArrayList<>();
        long totalCount = 0L;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = params.prepare(conn, sql.toString(), 1)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (totalCount == 0) {
                        totalCount = rs.getLong("total_count");
                    }
                    MvPoi poi = setMvPoi(rs);
                    entityList.add(poi);
                }
            }
        } catch (SQLException e) {
            log.error("[MvPoi] 카테고리 검색(with count) 쿼리 실행 중 오류 발생", e);
            throw new RuntimeException("Database query failed", e);
        }
        return new PoiPageResult(entityList, totalCount);
    }





    // 거리 정보를 포함한 위치 기반 검색
    public List<MvPoiLocation> findByLocationWithConditions(String category, String name,
                                                    Double latitude, Double longitude, Double radius) {

        StringBuilder sql = new StringBuilder(SQL_MV_LOCATION_QUERY);
        SqlParams params = new SqlParams();
        sql = getQueryFindByLocCategory(sql, category, name, params);
        sql.append(distanceConfig.getDistanceFilterSql(latitude, longitude, radius));
        sql.append(SQL_ORDER_BY_DISTANCE);

        log.debug("[MvPoi] 거리 정보 포함 위치 기반 검색 실행 쿼리: {}", sql);
        
        List<MvPoiLocation> entityList = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = params.prepare(conn, sql.toString(), 3)) {
            
            // 거리 계산을 위한 파라미터 설정 (longitude, latitude)
            ps.setDouble(1, longitude);
            ps.setDouble(2, latitude);
            
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MvPoiLocation poi = setMvPoiLocation(rs);
                    entityList.add(poi);
                }
            }
        } catch (SQLException e) {
            log.error("[MvPoi] 거리 정보 포함 위치 기반 쿼리 실행 중 오류 발생", e);
            throw new RuntimeException("Database query failed", e);
        }

        return entityList;
    }

    public PoiPageResult<MvPoiLocation> findByLocationWithConditionsAndPagingCount(String category, String name,
                                                                           Double latitude, Double longitude, Double radius, int offset, int size) {

        StringBuilder sql = new StringBuilder(SQL_MV_LOCATION_QUERY_WITH_COUNT);
        SqlParams params = new SqlParams();
        sql = getQueryFindByLocCategory(sql, category, name, params);
        sql.append(distanceConfig.getDistanceFilterSql(latitude, longitude, radius));
        sql.append(SQL_ORDER_BY_DISTANCE);
        sql = RepositoryUtils.addQueryOffset(sql, offset, size);

        log.debug("[MvPoi] 거리 정보 포함 위치 기반 검색(with count) 실행 쿼리: {}", sql);

        List<MvPoiLocation> entityList = new ArrayList<>();
        long totalCount = 0;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = params.prepare(conn, sql.toString(), 3)) {
            
            // 거리 계산을 위한 파라미터 설정 (longitude, latitude)
            ps.setDouble(1, longitude);
            ps.setDouble(2, latitude);
            
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (totalCount == 0) {
                        totalCount = rs.getLong("total_count");
                    }
                    MvPoiLocation poi = setMvPoiLocation(rs);
                    entityList.add(poi);
                }
            }
        } catch (SQLException e) {
            log.error("[MvPoi] 거리 정보 포함 위치 기반(with count) 쿼리 실행 중 오류 발생", e);
            throw new RuntimeException("Database query failed", e);
        }

        return new PoiPageResult<>(entityList, totalCount);
    }



    /**
     * 카테고리 조건 — search_filter 에 그 카테고리 키가 있는가. 키 값은 바인딩한다.
     * <p>jsonb 키 존재 연산자 {@code ?} 는 PreparedStatement 에서 바인딩 자리로 해석되므로 같은 뜻의 함수
     * {@code jsonb_exists} 를 쓴다.</p>
     */
    static String categoryCondition(String category, SqlParams params) {
        params.add(category);
        return "jsonb_exists(" + SQL_MV_CATEGORY_COL + ", ?)";
    }

    private StringBuilder getQueryFindByCategorySubCate(String baseQuery, String category, String subCate, String name, SqlParams params) {
        StringBuilder sql = new StringBuilder(baseQuery);
        boolean hasCategory = category != null && !category.isEmpty();
        boolean hasSubCate = subCate != null && !subCate.isEmpty();
        boolean hasName = name != null && !name.isEmpty();

        if (hasCategory) {
            sql.append("AND ").append(categoryCondition(category, params)).append(" ");
            if (hasSubCate) {
                if (subCate.contains(",")) {
                    String[] subCates = subCate.split(",");
                    sql.append("AND (");
                    for (int i = 0; i < subCates.length; i++) {
                        if (i > 0) sql.append(" OR ");
                        sql.append(SQL_MV_CATEGORY_COL).append("->>CAST(? AS text) = ? ");
                        params.add(category).add(subCates[i].trim());
                    }
                    sql.append(") ");
                } else {
                    sql.append("AND ").append(SQL_MV_CATEGORY_COL).append("->>CAST(? AS text) LIKE ? ");
                    params.add(category).addContains(subCate.trim());
                }
            }
        }
        if (hasName) {
            sql.append("AND title LIKE ? ");
            params.addContains(name);
        }
        sql.append(SQL_MV_ORDER_BY);

        return sql;
    }


    private StringBuilder getQueryFindByLocCategory(StringBuilder sql, String category, String name, SqlParams params) {
        if (category != null && !category.isEmpty()) {
            sql.append("AND ").append(categoryCondition(category, params)).append(" ");
        }
        if (name != null && !name.isEmpty()) {
            sql.append("AND title LIKE ? ");
            params.addContains(name);
        }
        return sql;
    }





    private MvPoi setMvPoi(ResultSet rs) throws SQLException {
        MvPoi poi = new MvPoi();
        poi.setPoiId(rs.getLong("poi_id"));
        poi.setLanguageCode(rs.getString("language_code"));
        poi.setTitle(rs.getString("title"));
        poi.setSummary(rs.getString("summary"));
        poi.setBasicInfo(rs.getString("basic_info"));
        poi.setAddressCode(rs.getString("address_code"));
        poi.setAddressRoad(rs.getString("address_road"));
        poi.setAddressDetail(rs.getString("address_detail"));
        poi.setLatitude(rs.getObject("latitude", Double.class));
        poi.setLongitude(rs.getObject("longitude", Double.class));
        poi.setDetailJson(rs.getString("detail_json"));
        poi.setSearchFilterJson(rs.getString("search_filter_json"));
        return poi;
    }

        private MvPoiLocation setMvPoiLocation(ResultSet rs) throws SQLException {
        // 직접 Location 객체 생성 (메모리 효율성)
        return new MvPoiLocation(
            rs.getLong("poi_id"),
            rs.getString("language_code"),
            rs.getString("title"),
            rs.getString("summary"),
            rs.getString("basic_info"),
            rs.getString("address_code"),
            rs.getString("address_road"),
            rs.getString("address_detail"),
            rs.getObject("latitude", Double.class),
            rs.getObject("longitude", Double.class),
            rs.getString("detail_json"),
            rs.getString("search_filter_json"),
            rs.getInt("distance")
        );
    }
}
