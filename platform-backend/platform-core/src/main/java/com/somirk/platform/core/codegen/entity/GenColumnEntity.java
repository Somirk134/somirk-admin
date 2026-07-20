package com.somirk.platform.core.codegen.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;

import java.util.UUID;

@Table("gen_column")
public class GenColumnEntity {
    @Id
    private UUID id;
    private UUID tableId;
    private String columnName;
    private String columnComment;
    private String columnType;
    private String javaType;
    private String javaField;
    private int isPk;
    private int isIncrement;
    private int isRequired;
    private int isInsert;
    private int isEdit;
    private int isList;
    private int isQuery;
    private String queryType;
    private String htmlType;
    private String dictType;
    private int sort;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getTableId() { return tableId; }
    public void setTableId(UUID tableId) { this.tableId = tableId; }
    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }
    public String getColumnComment() { return columnComment; }
    public void setColumnComment(String columnComment) { this.columnComment = columnComment; }
    public String getColumnType() { return columnType; }
    public void setColumnType(String columnType) { this.columnType = columnType; }
    public String getJavaType() { return javaType; }
    public void setJavaType(String javaType) { this.javaType = javaType; }
    public String getJavaField() { return javaField; }
    public void setJavaField(String javaField) { this.javaField = javaField; }
    public int getIsPk() { return isPk; }
    public void setIsPk(int isPk) { this.isPk = isPk; }
    public int getIsIncrement() { return isIncrement; }
    public void setIsIncrement(int isIncrement) { this.isIncrement = isIncrement; }
    public int getIsRequired() { return isRequired; }
    public void setIsRequired(int isRequired) { this.isRequired = isRequired; }
    public int getIsInsert() { return isInsert; }
    public void setIsInsert(int isInsert) { this.isInsert = isInsert; }
    public int getIsEdit() { return isEdit; }
    public void setIsEdit(int isEdit) { this.isEdit = isEdit; }
    public int getIsList() { return isList; }
    public void setIsList(int isList) { this.isList = isList; }
    public int getIsQuery() { return isQuery; }
    public void setIsQuery(int isQuery) { this.isQuery = isQuery; }
    public String getQueryType() { return queryType; }
    public void setQueryType(String queryType) { this.queryType = queryType; }
    public String getHtmlType() { return htmlType; }
    public void setHtmlType(String htmlType) { this.htmlType = htmlType; }
    public String getDictType() { return dictType; }
    public void setDictType(String dictType) { this.dictType = dictType; }
    public int getSort() { return sort; }
    public void setSort(int sort) { this.sort = sort; }
}
