package taack.solr

import groovy.transform.CompileStatic
import org.grails.datastore.gorm.GormEntity

/**
 * Query for {@link taack.domain.TaackSearchService#searchHits(taack.solr.SolrHitQuery)}: full text search returning raw hits
 * instead of a block, for callers that render the results themselves (APIs, MCP tools).
 */
@CompileStatic
final class SolrHitQuery {
    /** Query, in edismax syntax. Blank means every document. */
    String q
    /** Classes to search. Empty means every registered class. */
    Collection<Class<? extends GormEntity>> classes = []
    /** Solr filter queries, e.g. {@code dateCreated_dt:[2024-01-01T00:00:00Z TO *]}. */
    List<String> filterQueries = []
    int start = 0
    int rows = 50
    /** Highlighted passages per field. */
    int snippets = 3
    /** Approximate length, in characters, of each highlighted passage. */
    int fragSize = 300
    /**
     * Factor applied to the boost of phonetic fields ({@link SolrFieldType#TXT_NO_ACCENT}). They find names despite typos,
     * but also unrelated words that sound alike: lower it to rank exact words first.
     */
    float phoneticBoost = 1f
    /** Language of the field labels. */
    Locale locale = Locale.ENGLISH
}

/**
 * Passages of one field that match the query. Matching terms are wrapped in {@code <em>}.
 */
@CompileStatic
final class SolrHighlight {
    /** Solr field, e.g. {@code fileContent_txt}. */
    String field
    /** Translated field label. */
    String label
    List<String> snippets
}

/**
 * One document found by {@link taack.domain.TaackSearchService#searchHits(taack.solr.SolrHitQuery)}.
 * The caller must check that the current user may see the entity before showing anything of it.
 */
@CompileStatic
final class SolrHit {
    Class<? extends GormEntity> type
    Long id
    Float score
    List<SolrHighlight> highlights
}

@CompileStatic
final class SolrHits {
    /** Number of matching documents, before any access check. */
    long numFound
    List<SolrHit> hits
    /** Number of matching documents per class simple name. */
    Map<String, Long> typeCounts
}
