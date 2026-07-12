package com.printpadi.tools;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;

import java.util.List;
import java.util.Map;

/** Backing bean for tools/index.xhtml. */
@Named("toolsIndex")
@RequestScoped
public class ToolsIndexBean {

    public List<Map.Entry<String, ToolDef>> getFeatured() {
        return ToolsCatalog.featured();
    }

    public List<Map.Entry<String, ToolDef>> getTools() {
        return ToolsCatalog.nonFeatured();
    }
}
