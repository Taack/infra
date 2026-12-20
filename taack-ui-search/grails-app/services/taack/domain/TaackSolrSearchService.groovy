package taack.domain

import grails.compiler.GrailsCompileStatic
import grails.util.Pair
import grails.web.api.WebAttributes
import jakarta.annotation.PreDestroy
import org.apache.solr.client.solrj.SolrClient
import org.apache.solr.client.solrj.SolrQuery
import org.apache.solr.client.solrj.SolrRequest
import org.apache.solr.client.solrj.impl.HttpJdkSolrClient
import org.apache.solr.client.solrj.request.schema.AnalyzerDefinition
import org.apache.solr.client.solrj.request.schema.FieldTypeDefinition
import org.apache.solr.client.solrj.request.schema.SchemaRequest
import org.apache.solr.client.solrj.response.FacetField
import org.apache.solr.client.solrj.response.GroupResponse
import org.apache.solr.client.solrj.response.QueryResponse
import org.apache.solr.client.solrj.response.RangeFacet
import org.apache.solr.common.SolrDocument
import org.apache.solr.common.SolrInputDocument
import org.apache.tika.metadata.Metadata
import org.apache.tika.parser.AutoDetectParser
import org.apache.tika.parser.ParseContext
import org.apache.tika.parser.ocr.TesseractOCRConfig
import org.apache.tika.sax.BodyContentHandler
import org.codehaus.groovy.runtime.MethodClosure as MC
import org.grails.datastore.gorm.GormEnhancer
import org.grails.datastore.gorm.GormEntity
import org.grails.datastore.gorm.GormStaticApi
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.MessageSource
import org.springframework.web.servlet.support.RequestContextUtils as RCU
import taack.solr.*
import taack.ui.TaackUiConfiguration
import taack.ui.dsl.UiBlockSpecifier
import taack.ui.dsl.UiTableSpecifier
import taack.ui.dsl.block.BlockSpec
import taack.ui.dsl.common.ActionIcon
import taack.ui.dsl.common.IconStyle
import taack.ui.dump.Parameter

import javax.management.BadAttributeValueExpException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicBoolean

@GrailsCompileStatic
final class TaackSolrSearchService implements WebAttributes {

    @Autowired
    MessageSource messageSource

//    private SolrClient solrClient

//    @PostConstruct
//    void init() {
//        solrClient = new HttpJdkSolrClient.Builder(TaackUiConfiguration.solrUrl)
//                .build()
//    }

    final UiBlockSpecifier search(String q, MC search, Map<Class<? extends GormEntity>, Pair<TaackSearchService.IIndexService, SolrSpecifier>> mapSolrSpecifier, Class<? extends GormEntity>... classes) {
        List<String> facetsClicked = params.list('facetsClicked')
        List<String> rangesClicked = params.list('rangesClicked')
        SolrQuery sq = new SolrQuery(q)
        sq.add('defType', 'edismax')
//        sq.add('facet.limit', '-1')
        sq.add('hl.snippets', '4')
        sq.add('hl.mergeContiguous', 'true')
        sq.add('hl.highlightMultiTerm', 'true')
        sq.add('facet.mincount', '1')
        //sq.add('facet.range', 'lastUpdated_dt')
        //sq.add('facet.range', 'lastUpdated_dt')
        sq.add('facet.range', 'dateCreated_dt')
        sq.add('facet.range', 'lastUpdated_dt')
        sq.add('facet.range.start', 'NOW/MONTHS-10YEARS')
        sq.add('facet.range.end', 'NOW/MONTHS')
        sq.add('facet.range.gap', '+12MONTHS')
        sq.add('f.lastUpdated_dt.facet.range.start', 'NOW/MONTHS-10YEARS')
        sq.add('f.lastUpdated_dt.facet.range.end', 'NOW/MONTHS')
        sq.add('f.lastUpdated_dt.facet.range.gap', '+12MONTHS')
        sq.add('f.dateCreated_dt.facet.range.start', 'NOW/MONTHS-10YEARS')
        sq.add('f.dateCreated_dt.facet.range.end', 'NOW/MONTHS')
        sq.add('f.dateCreated_dt.facet.range.gap', '+12MONTHS')
        sq.add('ps', '7')
        sq.add('group', 'false')
        sq.rows = 70
        //sq.add('group.field', 'type_s')
        //sq.add('group.limit', '10')

        for (String f in facetsClicked) {
            sq.add('fq', f.replace(';', ':'))
        }
        for (String r in rangesClicked) {
            sq.add('fq', r.replace(';', ':'))
        }

        def targetClasses = (classes ?: mapSolrSpecifier.keySet()) as Collection<Class<? extends GormEntity>>
        sq.addFacetField('type_s')
        Map<String, String> i18nMap = [:]
        Map<String, Class> classMap = [:]
        Set<String> highlightFields = []
        Set<String> queryFields = []
        String fqType = "type_s:${targetClasses*.simpleName.join(' OR type_s:')}"
        sq.add('fq', fqType)
        for (def c in targetClasses) {
            def s = mapSolrSpecifier[c]?.bValue
            def visitor = new SolrSearcherVisitor(RCU.getLocale(webRequest.request), messageSource)
            s.visitSolr(visitor)
            for (def f in visitor.facets) {
                sq.addFacetField(f)
            }
            i18nMap.putAll visitor.i18nMap
            classMap.put c.simpleName, c
            highlightFields.addAll visitor.fields
            queryFields.addAll visitor.boostFields
        }
        sq.addHighlightField(highlightFields.join(' '))
        sq.add('qf', queryFields.join(' '))
        SolrClient solrClient = newSolrClient

        QueryResponse queryResponse = solrClient.query(sq, SolrRequest.METHOD.POST)
        GroupResponse groupResponse = queryResponse.groupResponse
        List<FacetField> facets = queryResponse.facetFields
        List<RangeFacet> ranges = queryResponse.facetRanges
        Map<String, Map<String, List<String>>> highlighting = queryResponse.highlighting
        def response = queryResponse.response

        new UiBlockSpecifier().ui {
            row {
                col BlockSpec.Width.THIRD, {
                    ajaxBlock 'range', {
                        table new UiTableSpecifier().ui {
                            for (def r in ranges) {
                                if (i18nMap[r.name]) {
                                    header {
                                        column {
                                            label(i18nMap[r.name] ?: 'Type')
                                        }
                                    }
                                    for (def c in r.counts) {
                                        String currentRange = "${r.name};[${c.value} TO ${c.value}+6MONTHS]"
                                        row {
                                            rowColumn() {
                                                if (rangesClicked.contains(currentRange)) rowAction ActionIcon.DELETE * IconStyle.SCALE_DOWN, search as MC, [rangesClicked: rangesClicked - [currentRange], facetsClicked: facetsClicked, q: q]
                                                else rowAction ActionIcon.FILTER * IconStyle.SCALE_DOWN, search, [rangesClicked: rangesClicked + [currentRange], facetsClicked: facetsClicked, q: q] as Map<String, ?>
                                                rowField c.value + "(${c.count})"
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    ajaxBlock 'faceting', {
                        table new UiTableSpecifier().ui {
                            for (def f in facets) {
                                header {
                                    column(2) {
                                        label(i18nMap[f.name] ?: 'Type')
                                    }
                                }
                                for (def v in f.values) {
                                    String currentFacet = "${f.name ?: 'type_s'};${v.name}"
                                    row {
                                        rowColumn {
                                            if (facetsClicked.contains(currentFacet)) rowAction ActionIcon.DELETE * IconStyle.SCALE_DOWN, search, [facetsClicked: facetsClicked - [currentFacet], rangesClicked: rangesClicked, q: q]
                                            else rowAction ActionIcon.FILTER * IconStyle.SCALE_DOWN, search, [facetsClicked: facetsClicked + [currentFacet], rangesClicked: rangesClicked, q: q]
                                            rowField v.name + "(${v.count})"
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                col BlockSpec.Width.TWO_THIRD, {
                    ajaxBlock 'results', {
                        table new UiTableSpecifier().ui {
                            for (def resp in response['response']) {
                                def docId = resp['id'] as String
                                def hl = highlighting[docId]
                                def iSep = docId.lastIndexOf('-')
                                def solrSpecifier = mapSolrSpecifier[classMap[docId.substring(0, iSep)]]?.bValue
                                String idPart = docId.substring(iSep + 1)
                                // Solr knows nothing of rights: show nothing of a hit, not even its label, the user may not see.
                                if (solrSpecifier && idPart.isLong() && maySee(mapSolrSpecifier, solrSpecifier.type, idPart.toLong())) {
                                    def id = idPart.toLong()
                                    row {
                                        rowColumn(2) {
                                            TaackGormClass c = TaackGormClassRegisterService.getTaackGormClass(solrSpecifier.type.name)
                                            if (c) {
                                                String label = c.showLabel.call(id)
                                                String prefix = c.typeLabel?.call(id)
                                                if (prefix) {
                                                    label = prefix + ': ' + label
                                                }
                                                rowAction(ActionIcon.SELECT * IconStyle.SCALE_DOWN, c.showMethod, id)
                                                rowField label
                                            }
                                        }
                                    }
                                    for (def hli in hl) {
                                        row {
                                            rowField i18nMap[hli.key]
                                            rowField hli.value.join(', ')
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    final SolrHits searchHits(SolrHitQuery query, Map<Class<? extends GormEntity>, Pair<TaackSearchService.IIndexService, SolrSpecifier>> mapSolrSpecifier) {
        Collection<Class<? extends GormEntity>> targetClasses = (query.classes ?: mapSolrSpecifier.keySet()).findAll { mapSolrSpecifier.containsKey(it) }
        if (!targetClasses) return new SolrHits(numFound: 0, hits: [], typeCounts: [:])

        SolrQuery sq = new SolrQuery(query.q?.trim() ?: '*:*')
        sq.add('defType', 'edismax')
        sq.add('q.alt', '*:*')
        sq.add('ps', '7')
        sq.setFields('id', 'score')
        sq.start = Math.max(0, query.start)
        sq.rows = Math.max(1, query.rows)
        sq.add('hl', 'true')
        sq.add('hl.snippets', query.snippets.toString())
        sq.add('hl.method', 'unified')
        sq.add('hl.fragsize', query.fragSize.toString())
        // Extracted text has few sentence ends: cut on words, or a passage can be thousands of characters long.
        sq.add('hl.bs.type', 'WORD')
        sq.add('hl.fragsizeIsMinimum', 'false')
        sq.add('hl.highlightMultiTerm', 'true')
        // Extracted file contents are up to 500,000 characters: the default (51,200) misses matches past the start.
        sq.add('hl.maxAnalyzedChars', '1000000')
        sq.add('facet', 'true')
        sq.add('facet.mincount', '1')
        sq.addFacetField('type_s')
        sq.add('fq', "type_s:(${targetClasses*.simpleName.join(' OR ')})".toString())
        for (String fq in query.filterQueries) sq.add('fq', fq)

        Map<String, String> labels = [:]
        Map<String, Class<? extends GormEntity>> classMap = [:]
        Set<String> highlightFields = []
        Set<String> queryFields = []
        for (Class<? extends GormEntity> c in targetClasses) {
            SolrSearcherVisitor visitor = new SolrSearcherVisitor(query.locale, messageSource)
            try {
                mapSolrSpecifier[c].bValue.visitSolr(visitor)
            } catch (Exception e) {
                // A specifier must accept a null entity; one that does not must not break the search of the others.
                log.error("SolrSpecifier of ${c.name} fails without entity, its fields are not searched", e)
                continue
            }
            labels.putAll visitor.i18nMap
            classMap.put c.simpleName, c
            highlightFields.addAll visitor.fields
            queryFields.addAll visitor.boostFields.collect { String f -> phoneticBoosted(f, query.phoneticBoost) }
        }
        sq.add('hl.fl', highlightFields.join(' '))
        sq.add('qf', queryFields.join(' '))

        QueryResponse response = newSolrClient.withCloseable { SolrClient client -> client.query(sq, SolrRequest.METHOD.POST) }
        Map<String, Map<String, List<String>>> highlighting = response.highlighting ?: [:]
        List<SolrHit> hits = []
        for (SolrDocument doc in response.results) {
            String docId = doc.getFieldValue('id') as String
            int iSep = docId.lastIndexOf('-')
            Class<? extends GormEntity> type = iSep > 0 ? classMap[docId.substring(0, iSep)] : null
            if (!type || !docId.substring(iSep + 1).isLong()) continue
            List<SolrHighlight> highlights = highlighting[docId]?.findAll { it.value }?.collect {
                new SolrHighlight(field: it.key, label: labels[it.key] ?: it.key, snippets: it.value)
            } ?: []
            hits << new SolrHit(type: type, id: docId.substring(iSep + 1).toLong(), score: doc.getFieldValue('score') as Float, highlights: highlights)
        }
        Map<String, Long> typeCounts = response.getFacetField('type_s')?.values?.collectEntries { [(it.name): it.count] } ?: [:]
        new SolrHits(numFound: response.results.numFound, hits: hits, typeCounts: typeCounts)
    }

    /** @param field a qf entry, {@code name^boost} */
    private static String phoneticBoosted(String field, float factor) {
        int at = field.lastIndexOf('^')
        if (factor == 1f || at < 0 || !field.substring(0, at).endsWith(SolrFieldType.TXT_NO_ACCENT.suffix)) return field
        "${field.substring(0, at)}^${field.substring(at + 1).toFloat() * factor}"
    }

    /** Entities read and sent to Solr together: each batch has its own Hibernate session, so memory stays flat. */
    private static final int INDEX_BATCH = 100
    /** Incremental changes are committed within this delay, rather than once per save. */
    private static final int COMMIT_WITHIN_MS = 10_000
    /** Marks the documents written by a full reindex; the others are removed when it ends. */
    private static final String INDEX_RUN_FIELD = 'indexRun_l'
    /** Documents that tagCsv writes, which no reindex rebuilds. */
    private static final String TAG_CSV_TYPE = 'TagCSV'

    /**
     * One thread for every write to the index: an incremental change queued during a full reindex runs after it, so the
     * reindex cannot remove what the change wrote.
     */
    private final ExecutorService indexer = Executors.newSingleThreadExecutor({ Runnable r ->
        Thread t = new Thread(r, 'solr-indexer')
        t.daemon = true
        t
    } as ThreadFactory)
    private final AtomicBoolean fullIndexRunning = new AtomicBoolean()

    @PreDestroy
    void stopIndexer() {
        indexer.shutdownNow()
    }

    final boolean maySee(Map<Class<? extends GormEntity>, Pair<TaackSearchService.IIndexService, SolrSpecifier>> mapSolrSpecifier,
                         Class<? extends GormEntity> type, Long id) {
        TaackGormClass c = TaackGormClassRegisterService.getTaackGormClass(type.name)
        if (!c?.showMethod || id == null || !GormEnhancer.findStaticApi(type).exists(id)) return false
        if (!Parameter.taackUiEnabler.hasAccess(c.showMethod, id)) return false
        MC access = mapSolrSpecifier[type]?.bValue?.accessAction
        access == null || Parameter.taackUiEnabler.hasAccess(access, id)
    }

    /**
     * @param onlyName simple name of the one class to reindex, or null for all
     * @return false if a reindex is already running
     */
    final boolean indexAll(Map<Class<? extends GormEntity>, Pair<TaackSearchService.IIndexService, SolrSpecifier>> mapSolrSpecifier, String onlyName) {
        if (!fullIndexRunning.compareAndSet(false, true)) {
            log.warn "A full reindex is already running"
            return false
        }
        indexer.execute({
            long run = System.currentTimeMillis()
            log.info "Full reindex ${run} starts${onlyName ? " for ${onlyName}" : ''}"
            try {
                createSolrSchemas()
                List<String> failed = []
                mapSolrSpecifier.each { Class<? extends GormEntity> type, Pair<TaackSearchService.IIndexService, SolrSpecifier> p ->
                    if (!onlyName || type.simpleName == onlyName) {
                        boolean done
                        try {
                            done = indexAllClass(type, p.aValue, p.bValue, run)
                        } catch (Exception e) {
                            log.error("Cannot index ${type.name}", e)
                            done = false
                        }
                        if (!done) failed << type.simpleName
                    }
                }
                // Documents this run did not write are stale, except those of a class that could not be listed.
                String kept = ([TAG_CSV_TYPE] + failed).collect { "-type_s:\"${it}\"" }.join(' ')
                String stale = onlyName ? "type_s:\"${onlyName}\" -${INDEX_RUN_FIELD}:${run}" : "*:* -${INDEX_RUN_FIELD}:${run} ${kept}"
                newSolrClient.withCloseable { SolrClient client ->
                    client.deleteByQuery(stale)
                    client.commit()
                }
                log.info "Full reindex ${run} ends${failed ? ", could not list ${failed}" : ''}"
            } catch (Throwable e) {
                log.error("Full reindex ${run} failed", e)
            } finally {
                fullIndexRunning.set(false)
            }
        } as Runnable)
        true
    }

    /** @return false if the entities to index could not be listed */
    private boolean indexAllClass(Class<? extends GormEntity> type, TaackSearchService.IIndexService toIndex, SolrSpecifier solrSpecifier, long run) {
        GormStaticApi api = GormEnhancer.findStaticApi(type)
        List<Serializable> ids
        try {
            ids = api.withNewSession { toIndex.indexThose(type)?.collect { GormEntity e -> e.ident() } } as List<Serializable>
        } catch (Exception e) {
            log.error("Cannot list the ${type.name} to index", e)
            return false
        }
        log.info "indexAll ${type.name}: ${ids?.size() ?: 0}"
        if (!ids) return true
        int done = 0
        newSolrClient.withCloseable { SolrClient client ->
            for (List<Serializable> batch in ids.collate(INDEX_BATCH)) {
                List<SolrInputDocument> docs = api.withNewSession {
                    api.getAll(batch).findAll().collect { Object e -> toDocument(solrSpecifier, e as GormEntity, run) }
                } as List<SolrInputDocument>
                if (docs) addAll(client, docs)
                done += batch.size()
                if (done % 5000 < INDEX_BATCH) log.info "indexAll ${type.simpleName}: ${done}/${ids.size()}"
            }
            client.commit()
        }
        true
    }

    /** Sends documents in one request; if Solr refuses it, one by one, so that one bad document only loses itself. */
    private void addAll(SolrClient client, List<SolrInputDocument> docs, Integer commitWithinMs = null) {
        try {
            commitWithinMs ? client.add(docs, commitWithinMs) : client.add(docs)
        } catch (Exception batchError) {
            for (SolrInputDocument d in docs) {
                try {
                    commitWithinMs ? client.add(d, commitWithinMs) : client.add(d)
                } catch (Exception e) {
                    log.error("Solr refuses ${d.getFieldValue('id')}: ${e.message}")
                }
            }
        }
    }

    /** Indexes, or removes, the given entities in the background, once the transaction that changed them has committed. */
    final void indexChanged(Pair<TaackSearchService.IIndexService, SolrSpecifier> registration, Class<? extends GormEntity> type, Collection<Serializable> ids) {
        if (!registration || !ids) return
        List<Serializable> changed = new ArrayList<Serializable>(ids)
        indexer.execute({
            try {
                GormStaticApi api = GormEnhancer.findStaticApi(type)
                List<SolrInputDocument> docs = []
                List<String> removed = []
                api.withNewSession {
                    for (Serializable id in changed) {
                        GormEntity entity = api.get(id) as GormEntity
                        Boolean indexed = entity ? registration.aValue.isIndexed(entity) : Boolean.FALSE
                        if (indexed) docs << toDocument(registration.bValue, entity, null)
                        else if (indexed != null) removed << "${type.simpleName}-${id}".toString()
                    }
                }
                if (docs || removed) {
                    newSolrClient.withCloseable { SolrClient client ->
                        if (docs) addAll(client, docs, COMMIT_WITHIN_MS)
                        if (removed) client.deleteById(removed, COMMIT_WITHIN_MS)
                    }
                    log.info "index ${type.simpleName}: ${docs.size()} updated, ${removed.size()} removed"
                }
            } catch (Throwable e) {
                log.error("Cannot index ${type.simpleName} ${changed}", e)
            }
        } as Runnable)
    }

    final void indexOnlyEntity(SolrSpecifier solrSpecifier, GormEntity... entities) {
        List<SolrInputDocument> docs = entities.collect { GormEntity e -> toDocument(solrSpecifier, e, null) }
        newSolrClient.withCloseable { SolrClient client ->
            client.add(docs)
            client.commit()
        }
        log.info("indexed ${docs.size()} ${solrSpecifier.type.simpleName}")
    }

    private SolrInputDocument toDocument(SolrSpecifier solrSpecifier, GormEntity entity, Long run) {
        SolrInputDocument d = new SolrInputDocument([:])
        try {
            solrSpecifier.visitSolr(new SolrIndexerVisitor(d, entity, solrSpecifier.type), entity)
        } catch (Exception e) {
            // The fields set before the failure are still worth indexing.
            log.error("Cannot index ${solrSpecifier.type.simpleName} ${entity.ident()}: ${e.message}")
        }
        if (run != null) d.setField(INDEX_RUN_FIELD, run)
        d
    }

    private void createSolrSchemas() {
        SolrClient solrClient = newSolrClient

        try {
            def deleteDynamicFieldQuery = new SchemaRequest.DeleteDynamicField('*_noAccent')
            deleteDynamicFieldQuery.process(solrClient)
            def deleteFieldTypeQuery = new SchemaRequest.DeleteFieldType('text_noAccents')
            deleteFieldTypeQuery.process(solrClient)
            def deleteDynamicFieldTag = new SchemaRequest.DeleteDynamicField('*_tag')
            deleteDynamicFieldTag.process(solrClient)
            def deleteFieldTypeTag = new SchemaRequest.DeleteFieldType('name_tag')
            deleteFieldTypeTag.process(solrClient)
            solrClient.commit()
        } catch (e) {
            log.error "${e.message}"
        }

        AnalyzerDefinition analyzer = new AnalyzerDefinition()
        analyzer.charFilters = [['class': 'solr.MappingCharFilterFactory', 'mapping': 'mapping-ISOLatin1Accent.txt'] as Map<String, Object>]
        analyzer.tokenizer = ['class': 'solr.StandardTokenizerFactory'] as Map<String, Object>
        analyzer.filters = [['class': 'solr.LowerCaseFilterFactory'] as Map<String, Object>, ['class': 'solr.DoubleMetaphoneFilterFactory', 'inject': 'false'] as Map<String, Object>]
        FieldTypeDefinition definition = new FieldTypeDefinition()
        definition.analyzer = analyzer
        definition.attributes = [name: 'text_noAccents', 'class': 'solr.TextField'] as Map<String, Object>
        SchemaRequest.AddFieldType fieldTypeRequest = new SchemaRequest.AddFieldType(definition)
        fieldTypeRequest.process(solrClient)
        SchemaRequest.AddDynamicField dynamicFieldRequest = new SchemaRequest.AddDynamicField([name: '*_noAccent', type: 'text_noAccents'] as Map<String, Object>)
        dynamicFieldRequest.process(solrClient)

        solrClient.commit()

//        analyzer = new AnalyzerDefinition()
//        analyzer.tokenizer = ['class': 'solr.StandardTokenizerFactory'] as Map<String, Object>
//        analyzer.filters = [['class': 'solr.EnglishPossessiveFilterFactory'] as Map<String, Object>, ['class': 'solr.ASCIIFoldingFilterFactory'] as Map<String, Object>, ['class': 'solr.LowerCaseFilterFactory'] as Map<String, Object>]
//        definition = new FieldTypeDefinition()
//        definition.analyzer = analyzer
//        definition.attributes = [name: 'name_tag', 'class': 'solr.TextField', 'omitNorms': 'true', 'omitTermFreqAndPositions': 'true'] as Map<String, Object>
//        fieldTypeRequest = new SchemaRequest.AddFieldType(definition)
//        fieldTypeRequest.process(solrClient)
//        dynamicFieldRequest = new SchemaRequest.AddDynamicField([name: '*_tag', type: 'name_tag'] as Map<String, Object>)
//        dynamicFieldRequest.process(solrClient)
//        def nameField = new SchemaRequest.AddField([name: 'name', type: 'text_general'])
//        nameField.process(solrClient)
//        def nameTagField = new SchemaRequest.AddField([name: 'name_tag', type: 'tag', stored: false])
//        nameTagField.process(solrClient)
//        def copyField = new SchemaRequest.AddCopyField('name', ['name_tag'])
//        copyField.process(solrClient)

        String jsonReq = """\
        {
          "add-field-type":{
            "name":"tag",
            "class":"solr.TextField",
            "postingsFormat":"FST50",
            "omitNorms":true,
            "omitTermFreqAndPositions":true,
            "indexAnalyzer":{
              "tokenizer":{
                 "class":"solr.StandardTokenizerFactory" },
              "filters":[
                {"class":"solr.EnglishPossessiveFilterFactory"},
                {"class":"solr.ASCIIFoldingFilterFactory"},
                {"class":"solr.LowerCaseFilterFactory"},
                {"class":"solr.ConcatenateGraphFilterFactory", "preservePositionIncrements":false }
              ]},
            "queryAnalyzer":{
              "tokenizer":{
                 "class":"solr.StandardTokenizerFactory" },
              "filters":[
                {"class":"solr.EnglishPossessiveFilterFactory"},
                {"class":"solr.ASCIIFoldingFilterFactory"},
                {"class":"solr.LowerCaseFilterFactory"}
              ]}
            },
        
          "add-field":{"name":"name", "type":"text_general"},
        
          "add-field":{"name":"name_tag", "type":"tag", "stored":false },
        
          "add-copy-field":{"source":"name", "dest":["name_tag"]}
        }
        """.stripIndent()

        log.info "Configure solr tag ..."
        println jsonRequest(jsonReq, '/schema')



        String jsonReq2 = """\
        {
          "update-requesthandler" : {
            "name": "/tag",
            "class":"solr.TaggerRequestHandler",
            "defaults":{"field":"name_tag"}
          }
        }
        """.stripIndent()

        log.info "Configure solr tag request Handler ..."
        println jsonRequest(jsonReq2)

    }

    String fileContentToStringWithoutOcr(InputStream stream) {
        AutoDetectParser parser = new AutoDetectParser()
        BodyContentHandler handler = new BodyContentHandler(500_000)
        Metadata metadata = new Metadata()

        TesseractOCRConfig config = new TesseractOCRConfig()
        config.setSkipOcr(true)
        ParseContext context = new ParseContext()
        context.set(TesseractOCRConfig.class, config)
        parser.parse(stream, handler, metadata, context)
        handler.toString()
    }

    String fileContentToStringWithOcr(InputStream stream) {
        AutoDetectParser parser = new AutoDetectParser()
        BodyContentHandler handler = new BodyContentHandler(500_000)
        Metadata metadata = new Metadata()
        parser.parse(stream, handler, metadata)
        handler.toString()
    }

    SolrClient getNewSolrClient() {
        new HttpJdkSolrClient.Builder(TaackUiConfiguration.solrUrl).build()
    }

    void tagCsv(String type, ArrayList<String[]> csv, String sep = ',') {
        if (!csv[0][0] || csv[0][0] != 'id')
            throw new BadAttributeValueExpException("First field in lines[0][0] is not an 'id' field (lines[0][0] = ${csv?[0]?[0]})")

        SolrClient solrClient = newSolrClient
        boolean first = true
        String[] h
        for (String[] l : csv) {
            if (first) {
                first = false
                h = l
            } else if (l) {
                SolrInputDocument d = new SolrInputDocument([:])
                for (int i = 0; i < l.length && i < h.length; i++) {
                    d.addField(h[i], l[i].replaceAll('[",]', ''))
                }
                d.addField('type_s', 'TagCSV')
                d.addField('tag_s', type)
                try {
                    solrClient.add d
                } catch (e) {
                    log.error("Error indexing line $l")
                    log.error(e.message)
                }
            }
        }
        solrClient.commit()
    }

    String jsonRequest(String jsonString, String requestHandler = '/config') {
        String solrCoreUrl = TaackUiConfiguration.solrUrl + requestHandler

        URL url = new URL(solrCoreUrl)
        HttpURLConnection con = (HttpURLConnection) url.openConnection()
        con.setRequestMethod("POST")
        con.setRequestProperty("Content-type", "application/json")
        con.setRequestProperty("Accept", "application/json")
        con.setDoOutput(true)
        try (OutputStream os = con.getOutputStream()) {
            byte[] input = jsonString.getBytes("utf-8")
            os.write(input, 0, input.length)
        }

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(con.getInputStream(), "utf-8"))) {
            StringBuilder response = new StringBuilder()
            String responseLine = null
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim())
            }
            return "response.toString(): " + response.toString()
        } catch (e) {
            log.error(e.message)
            e.printStackTrace()
        }

    }

    List<String> tagRequest(String text, String fields) {
        String solrCoreUrl = TaackUiConfiguration.solrUrl + "/tag?overlaps=NO_SUB&tagsLimit=5000&&wt=csv&fl=$fields"

        URL url = new URL(solrCoreUrl)
        HttpURLConnection con = (HttpURLConnection) url.openConnection()
        con.setRequestMethod("POST")
        con.setRequestProperty("Content-type", "text/plain")
        con.setRequestProperty("Accept", "text/csv")
        con.setDoOutput(true)
        try (OutputStream os = con.getOutputStream()) {
            byte[] input = text.getBytes("utf-8")
            os.write(input, 0, input.length)
        }

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(con.getInputStream(), "utf-8"))) {
            return br.readLines()
        } catch (e) {
            log.error(e.message)
            e.printStackTrace()
        }

    }
}
