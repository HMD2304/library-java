package com.library.util;
import javafx.beans.DefaultProperty;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
@DefaultProperty("content")
public class FoldPanel extends VBox {
  private final Button toggle=new Button(); private final VBox body=new VBox();
  private Node content; private boolean rightSide,expanded=true,initialized; private double oldMin,oldPref,oldMax;
  public FoldPanel(){
    getStyleClass().add("fold-panel"); toggle.getStyleClass().add("fold-toggle");
    toggle.setMaxWidth(Double.MAX_VALUE); getChildren().addAll(toggle,body); VBox.setVgrow(body,Priority.ALWAYS);
    toggle.setOnAction(e->toggle()); updateArrow();
    // FXML sizes are applied before the panel is attached to a scene.
    sceneProperty().addListener((obs,previous,scene)->{if(scene!=null&&!initialized){initialized=true;if(expanded)toggle();}});
  }
  public void setContent(Node node){content=node;body.getChildren().setAll(node);VBox.setVgrow(node,Priority.ALWAYS);}
  public Node getContent(){return content;}
  public void setRightSide(boolean value){rightSide=value;updateArrow();}
  public boolean isRightSide(){return rightSide;}
  private void updateArrow(){toggle.setText(rightSide?(expanded?"›":"‹"):(expanded?"‹":"›"));
    toggle.setTooltip(new Tooltip(expanded?"Thu gọn bảng":"Mở rộng bảng"));}
  private void toggle(){
    if(expanded){oldMin=getMinWidth();oldPref=getPrefWidth();oldMax=getMaxWidth();
      body.setVisible(false);body.setManaged(false);setMinWidth(34);setPrefWidth(34);setMaxWidth(34);
    }else{setMinWidth(oldMin);setPrefWidth(oldPref);setMaxWidth(oldMax);body.setManaged(true);body.setVisible(true);}
    expanded=!expanded;updateArrow();
  }
}
