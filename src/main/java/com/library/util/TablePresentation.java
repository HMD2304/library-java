package com.library.util;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.text.Text;
public final class TablePresentation {
  private TablePresentation(){}
  public static void wrap(TableColumn<?,?>... columns){for(var column:columns)wrapColumn(column);}
  private static <S,T> void wrapColumn(TableColumn<S,T> column){
    column.setCellFactory(c->new TableCell<>(){
      {setWrapText(true);setAlignment(Pos.CENTER_LEFT);setTextOverrun(OverrunStyle.CLIP);}
      @Override protected void updateItem(T item,boolean empty){super.updateItem(item,empty);
        String value=empty||item==null?null:item.toString();
        setText(value);setGraphic(null);setTooltip(value==null?null:new Tooltip(value));
      }
    });
  }
  /** Give virtualized rows enough height for wrapped values at the current column widths. */
  @SafeVarargs public static <S> void fitRows(TableView<S> table,TableColumn<S,?>... columns){
    table.setFixedCellSize(-1);
    var previous=table.getRowFactory();
    table.setRowFactory(tv->{
      TableRow<S> row=previous==null?new TableRow<>():previous.call(tv);
      InvalidationListener measure=observable->{
        S item=row.getItem();double height=44;
        if(item!=null){for(TableColumn<S,?> col:columns){
          if(!col.isVisible())continue;Object value=col.getCellData(item);if(value==null)continue;
          Text text=new Text(value.toString());text.setFont(row.getFont());
          text.setWrappingWidth(Math.max(12,col.getWidth()-24));
          height=Math.max(height,Math.ceil(text.getLayoutBounds().getHeight())+22);
        }}
        if(row.getPrefHeight()!=height){row.setMinHeight(height);row.setPrefHeight(height);row.setMaxHeight(height);}
      };
      // Keep the delegate alive for the row, while columns hold only weak listeners.
      row.getProperties().put(TablePresentation.class,measure);
      var weak=new WeakInvalidationListener(measure);
      row.itemProperty().addListener(weak);row.fontProperty().addListener(weak);
      for(var col:columns)col.widthProperty().addListener(weak);
      measure.invalidated(row.itemProperty());return row;
    });
  }
}
