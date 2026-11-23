package taack.render

import grails.compiler.GrailsCompileStatic
import grails.plugin.springsecurity.annotation.Secured
import taack.wysiwyg.Asciidoc

import java.nio.file.Path

@GrailsCompileStatic
@Secured('isAuthenticated()')
class TaackAsciidocController {

    def renderDiagram(String path) {
        Path diagramDir = new File(Asciidoc.pathAsciidocGenerated).canonicalFile.toPath()
        File diagram = new File(diagramDir.toFile(), path ?: '').canonicalFile
        String extension = diagram.name.tokenize('.').last()?.toLowerCase()

        if (!diagram.toPath().startsWith(diagramDir) || !diagram.isFile() || !(extension in ['svg', 'png'])) {
            render status: 404
            return
        }
        if (diagram.exists()) {
            String contentType = path.endsWith('png') ? 'image/png':'image/svg+xml'
            response.setContentType(contentType)
            response.setHeader('Content-disposition', "attachment;filename=${URLEncoder.encode(path, 'UTF-8')}")
            response.outputStream << diagram.bytes
        }
        response.outputStream.flush()
        response.outputStream.close()
    }
}