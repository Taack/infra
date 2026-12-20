package taack.solr

import groovy.transform.CompileStatic
import org.apache.solr.common.SolrInputDocument
import org.grails.datastore.gorm.GormEntity
import org.hibernate.proxy.HibernateProxy

@CompileStatic
class SolrIndexerVisitor implements ISolrIndexerVisitor {
    final SolrInputDocument document

    /**
     * @param type the class of the {@link SolrSpecifier}: it names the document, whatever the class of the instance
     * (a Hibernate proxy, a subclass), so that the search finds the type it registered
     */
    SolrIndexerVisitor(SolrInputDocument document, GormEntity entity, Class<? extends GormEntity> type) {
        this.document = document
        document.addField 'id', type.simpleName + '-' + entity.ident().toString()
        document.addField 'type_s', type.simpleName
    }

    SolrIndexerVisitor(SolrInputDocument document, GormEntity entity) {
        this(document, entity, entityClass(entity))
    }

    private static Class<? extends GormEntity> entityClass(GormEntity entity) {
        Class c = entity.class
        // A proxy is a generated subclass, named Entity$HibernateProxy… in recent Hibernate versions.
        if (entity instanceof HibernateProxy || c.name.contains('$HibernateProxy')) c = c.superclass
        c as Class<? extends GormEntity>
    }

    @Override
    void index(SolrFieldType fieldType, String fieldPrefix, Object value, boolean faceted = true, float boost) {
        document.addField(fieldPrefix + fieldType.suffix, value)
    }
}
