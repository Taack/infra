package taack.solr

import groovy.transform.CompileStatic
import org.grails.datastore.gorm.GormEntity
import org.codehaus.groovy.runtime.MethodClosure
import org.hibernate.proxy.HibernateProxy
/**
 * Specify how to index a domain
 *
 * See {@link taack.domain.TaackSearchService#registerSolrSpecifier(taack.domain.TaackSearchService.IIndexService, taack.solr.SolrSpecifier)}
 * To register a domain search.
 */
@CompileStatic
final class SolrSpecifier {
    final private Class<? extends GormEntity> type
    final private Closure closure
    final private MethodClosure accessAction

    /**
     * @param type The Gorm class
     * @param closure How to index fields for this class (See {@link SolrIndexerFieldSpec}). It is also called with a null
     * entity, to list the fields: it must then work on a new instance.
     */
    SolrSpecifier(Class<? extends GormEntity> type, @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = SolrIndexerFieldSpec) Closure closure) {
        this(type, null, closure)
    }

    /**
     * @param type The Gorm class
     * @param accessAction Action the user must also be allowed to call, with the entity id, to see a hit: its indexed
     * content may be more secret than its page, e.g. the download of a file. The show page of the type is always checked.
     * @param closure How to index fields for this class (See {@link SolrIndexerFieldSpec})
     */
    SolrSpecifier(Class<? extends GormEntity> type, MethodClosure accessAction,
                  @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = SolrIndexerFieldSpec) Closure closure) {
        if (type.isAssignableFrom(HibernateProxy)) this.type = type.superclass as Class<? extends GormEntity>
        else this.type = type
        this.closure = closure
        this.accessAction = accessAction
    }

    Class<? extends GormEntity> getType() {
        type
    }

    /** @return the action, besides the show page, that decides whether a user sees a hit, or null */
    MethodClosure getAccessAction() {
        accessAction
    }

    void visitSolr(final ISolrIndexerVisitor visitor, GormEntity entity = null) {
        closure.delegate = new SolrIndexerFieldSpec(visitor)
        closure.call(entity)
    }
}
