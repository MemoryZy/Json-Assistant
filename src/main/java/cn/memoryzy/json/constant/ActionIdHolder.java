package cn.memoryzy.json.constant;

/**
 * @author Memory
 * @since 2025/9/1
 */
public interface ActionIdHolder {

    String MAIN_ACTION_ID = "JsonAssistant.Action.Main";

    interface Main {
        String JSON_BEAUTIFY_ACTION_ID = "JsonAssistant.Action.JsonBeautifyAction";
        String JSON_MINIFY_ACTION_ID = "JsonAssistant.Action.JsonMinifyAction";
        String JSON_STRUCTURE_ACTION_ID = "JsonAssistant.Action.JsonStructureAction";
        String JSON_GRID_ACTION_ID = "JsonAssistant.Action.JsonGridAction";
        String JSON_TEXT_DIFF_ACTION_ID = "JsonAssistant.Action.JsonTextDiffAction";
        String JSON_ESCAPE_ACTION_ID = "JsonAssistant.Action.JsonEscapeAction";
        String SHORTCUT_ACTION_ID = "JsonAssistant.Action.ShortcutAction";
    }

    interface Convert {
        String CONVERT_OTHER_FORMATS_GROUP_ID = "JsonAssistant.Group.Convert";
        String TO_XML_ACTION_ID = "JsonAssistant.Action.ToXmlAction";
        String TO_YAML_ACTION_ID = "JsonAssistant.Action.ToYamlAction";
        String TO_TOML_ACTION_ID = "JsonAssistant.Action.ToTomlAction";
        String TO_URL_PARAM_ACTION_ID = "JsonAssistant.Action.ToUrlParamAction";
        String TO_PROPERTIES_ACTION_ID = "JsonAssistant.Action.ToPropertiesAction";
        String TO_JSON5_ACTION_ID = "JsonAssistant.Action.ToJson5Action";
        String TO_JSON_ACTION_ID = "JsonAssistant.Action.ToJsonAction";
        String TO_TYPESCRIPT_ACTION_ID = "JsonAssistant.Action.ToTypeScriptAction";
        String TO_CSV_ACTION_ID = "JsonAssistant.Action.ToCsvAction";
        String CSV_TO_JSON_ACTION_ID = "JsonAssistant.Action.CsvToJsonAction";
        String TO_BULK_KV_LINES_ACTION_ID = "JsonAssistant.Action.ToBulkKvLinesAction";
    }

    interface Organize {
        String ORGANIZE_JSON_GROUP_ID = "JsonAssistant.Group.OrganizeJson";
        String REMOVE_NULL_VALUE_ACTION_ID = "JsonAssistant.Action.RemoveNullValueAction";
        String REMOVE_EMPTY_VALUE_ACTION_ID = "JsonAssistant.Action.RemoveEmptyValueAction";
        String REMOVE_ZERO_VALUE_ACTION_ID = "JsonAssistant.Action.RemoveZeroValueAction";
        String REMOVE_ALL_VALUES_ACTION_ID = "JsonAssistant.Action.RemoveAllValuesAction";
    }

    interface Extract {
        String EXTRACT_GROUP_ID = "JsonAssistant.Group.Extract";
        String COPY_JSON_PATH_ACTION_ID = "JsonAssistant.Action.CopyJsonPathAction";
        String COPY_JSON_KEY_ACTION_ID = "JsonAssistant.Action.CopyJsonKeyAction";
        String COPY_JSON_VALUE_ACTION_ID = "JsonAssistant.Action.CopyJsonValueAction";
        String COPY_JSON_KEY_VALUE_ACTION_ID = "JsonAssistant.Action.CopyJsonKeyValueAction";
    }

    interface Extend {
        String EXTEND_GROUP_ID = "JsonAssistant.Group.Extend";
        String CONVERT_ALL_TIMESTAMP_ACTION_ID = "JsonAssistant.Action.ConvertAllTimestampAction";
        String EXPAND_ALL_NESTED_JSON_ACTION_ID = "JsonAssistant.Action.ExpandAllNestedJsonAction";
        String CONVERT_ALL_READABLE_TIME_ACTION_ID = "JsonAssistant.Action.ConvertAllReadableTimeAction";

        String FILL_JSON_COMMENT_FROM_CLASS_ACTION_ID = "JsonAssistant.Action.FillJsonCommentFromClassAction";
    }

    interface Sort {
        String SORT_GROUP_ID = "JsonAssistant.Group.Sort";

        String CASE_SENSITIVE_AZ_ACTION_ID = "JsonAssistant.Action.CaseSensitiveAZAction";
        String CASE_SENSITIVE_ZA_ACTION_ID = "JsonAssistant.Action.CaseSensitiveZAAction";
        String CASE_INSENSITIVE_AZ_ACTION_ID = "JsonAssistant.Action.CaseInsensitiveAZAction";
        String CASE_INSENSITIVE_ZA_ACTION_ID = "JsonAssistant.Action.CaseInsensitiveZAAction";
        String NATURAL_AZ_ACTION_ID = "JsonAssistant.Action.NaturalAZAction";
        String NATURAL_ZA_ACTION_ID = "JsonAssistant.Action.NaturalZAAction";
        String HEXA_ACTION_ID = "JsonAssistant.Action.HexaAction";
        String REVERSE_ACTION_ID = "JsonAssistant.Action.ReverseAction";
        String SHUFFLE_ACTION_ID = "JsonAssistant.Action.ShuffleAction";
        String LENGTH_ASC_ACTION_ID = "JsonAssistant.Action.LengthAscAction";
        String LENGTH_DESC_ACTION_ID = "JsonAssistant.Action.LengthDescAction";

    }

    interface Float {
        String EDITOR_FLOAT_GROUP_ID = "JsonAssistant.Group.PasteEditorFloatGroup";
    }

}
