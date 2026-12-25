package app.carnet.c9j;

import android.view.View;
import android.widget.Button;

import java.util.function.Consumer;

/** Choix du type de cardio : une rangée de boutons, le type retenu est précédé d'un point. */
final class SportUi {
    private SportUi() {}

    static View chips(Ui ui, String current, final Consumer<String> onPick) {
        Button[] bs = new Button[Sports.IDS.length];
        for (int i = 0; i < bs.length; i++) {
            final String id = Sports.IDS[i];
            bs[i] = ui.button((id.equals(Sports.norm(current)) ? "● " : "") + Sports.SHORT[i], "small", v -> onPick.accept(id));
        }
        return ui.row(bs);
    }
}
