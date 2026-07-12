package com.printpadi.tools;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

/** Backing bean for tools/result.xhtml. */
@Named("toolResult")
@RequestScoped
public class ToolResultBean {

    @Inject
    private ToolResultHolder holder;

    private ToolOutcome outcome;

    @PostConstruct
    void init() {
        outcome = holder.getOutcome();
    }

    public ToolOutcome getOutcome() {
        return outcome;
    }

    public boolean isReady() {
        return outcome != null;
    }
}
