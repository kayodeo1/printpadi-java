package com.printpadi.tools;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** One option field on a tool form (port of tools.views.TOOLS[*].fields entries). */
public class ToolField implements Serializable {

    public enum Widget {
        SELECT,
        TEXT,
        PASSWORD
    }

    private final String name;
    private final Widget widget;
    private final String label;
    private final String placeholder;
    private final List<Option> options;

    public ToolField(String name, Widget widget, String label) {
        this(name, widget, label, null, List.of());
    }

    public ToolField(String name, Widget widget, String label, String placeholder) {
        this(name, widget, label, placeholder, List.of());
    }

    public ToolField(String name, Widget widget, String label, String placeholder, List<Option> options) {
        this.name = name;
        this.widget = widget;
        this.label = label;
        this.placeholder = placeholder == null ? "" : placeholder;
        this.options = options == null ? List.of() : List.copyOf(options);
    }

    public String getName() {
        return name;
    }

    public Widget getWidget() {
        return widget;
    }

    public String getLabel() {
        return label;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public List<Option> getOptions() {
        return options;
    }

    public boolean isSelect() {
        return widget == Widget.SELECT;
    }

    public boolean isPassword() {
        return widget == Widget.PASSWORD;
    }

    public boolean isText() {
        return widget == Widget.TEXT;
    }

    public static final class Option implements Serializable {
        private final String value;
        private final String label;

        public Option(String value, String label) {
            this.value = value;
            this.label = label;
        }

        public String getValue() {
            return value;
        }

        public String getLabel() {
            return label;
        }
    }

    public static ToolField levelField() {
        List<Option> opts = new ArrayList<>();
        opts.add(new Option("light", "Light — best quality, modest saving"));
        opts.add(new Option("balanced", "Balanced — good quality, smaller file"));
        opts.add(new Option("strong", "Strong — smallest file, visible quality loss"));
        return new ToolField("level", Widget.SELECT, "Compression level", null, opts);
    }
}
