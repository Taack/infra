package taack.solr

import groovy.transform.CompileStatic
import org.grails.datastore.gorm.GormEntity
import org.grails.datastore.mapping.core.Datastore
import org.grails.datastore.mapping.engine.event.AbstractPersistenceEvent
import org.grails.datastore.mapping.engine.event.AbstractPersistenceEventListener
import org.grails.datastore.mapping.engine.event.EventType
import org.grails.datastore.mapping.engine.event.PostDeleteEvent
import org.grails.datastore.mapping.engine.event.PostInsertEvent
import org.grails.datastore.mapping.engine.event.PostUpdateEvent
import org.springframework.context.ApplicationEvent
import taack.domain.TaackSearchService

/**
 * Tells {@link TaackSearchService} which indexed entities are inserted, updated or deleted, so that the index follows them
 * without a full reindex.
 */
@CompileStatic
class SolrIndexEventListener extends AbstractPersistenceEventListener {
    private final TaackSearchService taackSearchService

    SolrIndexEventListener(Datastore datastore, TaackSearchService taackSearchService) {
        super(datastore)
        this.taackSearchService = taackSearchService
    }

    @Override
    protected void onPersistenceEvent(AbstractPersistenceEvent event) {
        Object entity = event.entityObject
        if (!(entity instanceof GormEntity) || event.entity == null) return
        Serializable id = (entity as GormEntity).ident()
        if (id == null) return
        taackSearchService.entityChanged(event.entity.javaClass as Class<? extends GormEntity>, id, event.eventType == EventType.PostDelete)
    }

    @Override
    boolean supportsEventType(Class<? extends ApplicationEvent> eventType) {
        eventType == PostInsertEvent || eventType == PostUpdateEvent || eventType == PostDeleteEvent
    }
}
