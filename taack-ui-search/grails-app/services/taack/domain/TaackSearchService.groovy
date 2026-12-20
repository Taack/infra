package taack.domain

import grails.compiler.GrailsCompileStatic
import grails.util.Pair
import org.codehaus.groovy.runtime.MethodClosure as MC
import org.grails.datastore.gorm.GormEntity
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import taack.solr.SolrHitQuery
import taack.solr.SolrHits
import taack.solr.SolrSpecifier
import taack.ui.dsl.UiBlockSpecifier
/**
 * Full text search service support.
 *
 * <p>To add domain to the search, in a service:
 * <pre>{@code
 * @GrailsCompileStatic
 *  class CrewSearchService implements TaackSearchService.IIndexService {
 *
 *      static lazyInit = false
 *      TaackSearchService taackSearchService
 *
 * @PostConstruct
 *      private void init() {
 *          taackSearchService.registerSolrSpecifier(this, new SolrSpecifier(User, { User u ->
 *              u ?= new User()
 *              indexField 'User Name (without Accents)', SolrFieldType.TXT_NO_ACCENT, u.username_
 *              indexField 'User Name', SolrFieldType.TXT_GENERAL, u.username_
 *              indexField 'First Name', SolrFieldType.TXT_NO_ACCENT, u.firstName_
 *              indexField 'Last Name', SolrFieldType.TXT_NO_ACCENT, u.lastName_
 *              indexField 'Subsidiary', SolrFieldType.POINT_STRING, 'mainSubsidiary', true, u.mainSubsidiary?.toString()
 *              indexField 'Business Unit', SolrFieldType.POINT_STRING, 'businessUnit', true, u.businessUnit?.toString()
 *              indexField 'Date Created', SolrFieldType.DATE, 0.5f, true, u.dateCreated_
 *              indexField 'User Created', SolrFieldType.POINT_STRING, 'userCreated', 0.5f, true, u.userCreated?.username
 *          }))
 *
 *          TaackGormClassRegisterService.register(
 *                  new TaackGormClass(User.class).build()
 *                          .setShowMethod(CrewController.&showUserFromSearch as MethodClosure)
 *                          .setShowLabel({ Long id ->
 *                              // define how to label the object
 *                          }).build()
 *          )
 *      }
 *
 * @Override
 *      List<? extends GormEntity> indexThose(Class<? extends GormEntity> toIndex) {
 *          if (toIndex.isAssignableFrom(Ticket2Issue)) return Ticket2Issue.findAllByActive(true)
 *          else null
 *      }
 * }</pre>
 *
 */
@GrailsCompileStatic
class TaackSearchService {

    TaackSolrSearchService taackSolrSearchService

    /**
     * Service interface allowing an application module to index its domain.
     *
     * Returned entities will be indexed as specified via {@link #registerSolrSpecifier(taack.domain.TaackSearchService.IIndexService, taack.solr.SolrSpecifier)}
     */
    interface IIndexService {
        /** @return every entity of this class to put in the index on a full reindex, or null if this service does not index it */
        List<? extends GormEntity> indexThose(Class<? extends GormEntity> toIndex)

        /**
         * Whether an entity that has just been saved belongs to the index, so that it is indexed, or removed, without
         * waiting for a full reindex. It must agree with {@link #indexThose}.
         *
         * @return true to index it, false to remove it from the index, null (the default) to leave the index as it is
         * until the next full reindex
         */
        default Boolean isIndexed(GormEntity entity) {
            null
        }
    }

    private static Map<Class<? extends GormEntity>, Pair<IIndexService, SolrSpecifier>> mapSolrSpecifier = [:]

    /**
     * Register the way each domain class will be indexed and faceted.
     *
     * @param indexService The service
     * @param solrSpecifier How to index data
     */
    final static void registerSolrSpecifier(IIndexService indexService, SolrSpecifier solrSpecifier) {
        mapSolrSpecifier.putIfAbsent(solrSpecifier.type, new Pair(indexService, solrSpecifier))
    }

    /**
     * Build search block
     *
     * @param q query
     * @param search Action that will display the block (that will call this method)
     * @param classes registered class
     * @return block with search results
     */
    final UiBlockSpecifier search(String q, MC search, Class<? extends GormEntity>... classes) {
        taackSolrSearchService.search(q, search, mapSolrSpecifier, classes)
    }

    /**
     * Full text search returning raw hits, for callers that render the results themselves (APIs, MCP tools).
     * Solr knows nothing of rights: check that the current user may see each hit before showing any of it.
     *
     * @param query What to search, see {@link SolrHitQuery}
     * @return hits in relevance order, with highlighted passages
     */
    final SolrHits searchHits(SolrHitQuery query) {
        taackSolrSearchService.searchHits(query, mapSolrSpecifier)
    }

    /**
     * @return the classes registered with {@link #registerSolrSpecifier}
     */
    final Set<Class<? extends GormEntity>> getIndexedClasses() {
        Collections.unmodifiableSet(mapSolrSpecifier.keySet())
    }

    /**
     * Whether the current user may see a hit: open the show page of its type, and call the access action of its
     * {@link SolrSpecifier} when it has one. A deleted entity is never seen.
     */
    final boolean maySee(Class<? extends GormEntity> type, Long id) {
        taackSolrSearchService.maySee(mapSolrSpecifier, type, id)
    }

    /**
     * Rebuilds the whole index in the background. The current index answers searches meanwhile; documents of entities
     * no longer indexed are removed at the end.
     *
     * @return false if a reindex is already running
     */
    final boolean indexAll() {
        taackSolrSearchService.indexAll(mapSolrSpecifier, null)
    }

    /**
     * Rebuilds the index of one class in the background, see {@link #indexAll}.
     *
     * @param name simple name of the class
     */
    final boolean indexAllOnly(String name) {
        taackSolrSearchService.indexAll(mapSolrSpecifier, name)
    }

    final void indexOnlyEntity(GormEntity... entities) {
        if (entities) {
            Class<? extends GormEntity> type = registeredClass(entities.first().class as Class<? extends GormEntity>)
            if (type) taackSolrSearchService.indexOnlyEntity(mapSolrSpecifier[type].bValue, entities)
        }
    }

    /**
     * Called by {@link taack.solr.SolrIndexEventListener} when an entity is inserted, updated or deleted: once the
     * transaction commits, the index follows the entities of a registered class, see {@link IIndexService#isIndexed}.
     */
    final void entityChanged(Class<? extends GormEntity> entityClass, Serializable id, boolean deleted) {
        Class<? extends GormEntity> type = registeredClass(entityClass)
        if (!type) return
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            taackSolrSearchService.indexChanged(mapSolrSpecifier[type], type, [id])
            return
        }
        Map<Class<? extends GormEntity>, Set<Serializable>> pending =
                TransactionSynchronizationManager.getResource(PENDING_CHANGES) as Map<Class<? extends GormEntity>, Set<Serializable>>
        if (pending == null) {
            pending = [:]
            TransactionSynchronizationManager.bindResource(PENDING_CHANGES, pending)
            final Map<Class<? extends GormEntity>, Set<Serializable>> changes = pending
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                void afterCompletion(int status) {
                    TransactionSynchronizationManager.unbindResourceIfPossible(PENDING_CHANGES)
                    if (status == STATUS_COMMITTED) {
                        changes.each { Class<? extends GormEntity> c, Set<Serializable> ids ->
                            taackSolrSearchService.indexChanged(mapSolrSpecifier[c], c, ids)
                        }
                    }
                }
            })
        }
        pending.computeIfAbsent(type, { new LinkedHashSet<Serializable>() }).add(id)
    }

    /** Key of the entities changed in the current transaction. */
    private static final Object PENDING_CHANGES = new Object()

    /** @return the registered class of an entity class: itself or a superclass, or null */
    private static Class<? extends GormEntity> registeredClass(Class<? extends GormEntity> entityClass) {
        for (Class c = entityClass; c != null && c != Object; c = c.superclass) {
            if (mapSolrSpecifier.containsKey(c)) return c as Class<? extends GormEntity>
        }
        null
    }

    String fileContentToStringWithoutOcr(InputStream stream) {
        taackSolrSearchService.fileContentToStringWithoutOcr(stream)
    }

    String fileContentToStringWithOcr(InputStream stream) {
        taackSolrSearchService.fileContentToStringWithOcr(stream)
    }

}
