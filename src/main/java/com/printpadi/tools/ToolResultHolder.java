package com.printpadi.tools;

import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;

import java.io.Serializable;

/** Holds the latest tool outcome for the result page (session flash equivalent). */
@Named("toolResultHolder")
@SessionScoped
public class ToolResultHolder implements Serializable {

    private static final long serialVersionUID = 1L;

    private ToolOutcome outcome;

    public ToolOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(ToolOutcome outcome) {
        this.outcome = outcome;
    }

    public void clear() {
        outcome = null;
    }
}
