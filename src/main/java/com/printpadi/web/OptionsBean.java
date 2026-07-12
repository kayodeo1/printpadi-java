package com.printpadi.web;

import com.printpadi.domain.Color;
import com.printpadi.domain.PaperSize;
import com.printpadi.domain.Sides;

import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.json.Json;
import jakarta.json.JsonObjectBuilder;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Step 2 backing bean — port of {@code printing.views.options}: per-file print
 * options, validated by {@link OptionParser} and remembered in the session for the
 * checkout step (Django's {@code print_options} session key).
 */
@Named("optionsBean")
@ViewScoped
public class OptionsBean implements Serializable {

    /** printing.forms.OPTION_FIELD_PREFIXES. */
    static final String[] OPTION_FIELD_PREFIXES =
            {"color-", "size-", "sides-", "copies-", "color_pages-"};

    @Inject
    private DraftStore draftStore;

    /** viewAction guard: no drafts means the customer skipped the upload step. */
    public void check() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (draftStore.isEmpty()) {
            Pages.info(fc, "Upload a document to get started.");
            Pages.redirect(fc, "/print/upload.xhtml");
        }
    }

    public String submit() {
        FacesContext fc = FacesContext.getCurrentInstance();
        Map<String, String> params = optionParams(fc);
        try {
            OptionParser.parse(params, draftStore.getDrafts());
        } catch (OptionValidationException e) {
            Pages.error(fc, e.getMessage());
            return null;
        }
        draftStore.setSavedOptions(params);
        Pages.redirect(fc, "/print/checkout.xhtml");
        return null;
    }

    /** Only the per-file option fields, like Django's prefix filter on request.POST. */
    private static Map<String, String> optionParams(FacesContext fc) {
        Map<String, String> params = new LinkedHashMap<>();
        fc.getExternalContext().getRequestParameterMap().forEach((k, v) -> {
            for (String prefix : OPTION_FIELD_PREFIXES) {
                if (k.startsWith(prefix)) {
                    params.put(k, v);
                    return;
                }
            }
        });
        return params;
    }

    public List<Draft> getDrafts() {
        return draftStore.getDrafts();
    }

    public Color[] getColors() {
        return Color.values();
    }

    public PaperSize[] getSizes() {
        return PaperSize.values();
    }

    public Sides[] getSidesChoices() {
        return Sides.values();
    }

    /** Saved options as JSON for the restore script (Django's json_script). */
    public String getSavedOptionsJson() {
        JsonObjectBuilder b = Json.createObjectBuilder();
        draftStore.getSavedOptions().forEach(b::add);
        return b.build().toString();
    }
}
