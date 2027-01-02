package cm.supptic.quizmaster.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.ListView;

/**
 * Liste affichée en entier, à placer dans un ScrollView. Un ListView ordinaire
 * y prend la hauteur d'une seule ligne : les autres cours seraient invisibles.
 */
public class FullHeightListView extends ListView {
    public FullHeightListView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec,
                MeasureSpec.makeMeasureSpec(Integer.MAX_VALUE >> 2, MeasureSpec.AT_MOST));
    }
}
