package git.artdeell.mojo.input;

import androidx.annotation.Keep;

/**
 * A named group of controls which can be shown or hidden together.
 * Every top-level control references its layer by index in {@link CustomControls#mLayerList}.
 */
@Keep
public class ControlLayer {
    public String name;
    /** Hidden layers are not shown in the editor and in-game */
    public boolean visible = true;
    public boolean displayInGame = true;
    public boolean displayInMenu = true;

    public ControlLayer() {
        this("Layer");
    }

    public ControlLayer(String name) {
        this.name = name;
    }

    /**
     * @param isGrabbing whether the game currently grabs the mouse (playing, no screen open)
     * @return whether controls of this layer should be shown in the current game state
     */
    public boolean isShown(boolean isGrabbing) {
        return visible && (isGrabbing ? displayInGame : displayInMenu);
    }
}
