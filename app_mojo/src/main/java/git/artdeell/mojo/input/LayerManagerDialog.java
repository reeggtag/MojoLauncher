package git.artdeell.mojo.input;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.List;

import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;

/**
 * Dialog to add, remove, rename and toggle control layers.
 */
public class LayerManagerDialog {
    private final Context mContext;
    private final ControlLayout mControlLayout;
    private final LayerAdapter mAdapter = new LayerAdapter();

    public LayerManagerDialog(Context context, ControlLayout controlLayout) {
        mContext = context;
        mControlLayout = controlLayout;
    }

    public void show() {
        if(mControlLayout.getLayout() == null) return;
        mControlLayout.removeEditWindow();

        ListView listView = new ListView(mContext);
        listView.setAdapter(mAdapter);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            mControlLayout.setActiveLayer(position);
            mAdapter.notifyDataSetChanged();
        });

        AlertDialog dialog = new AlertDialog.Builder(mContext)
                .setTitle(R.string.customctrl_layers)
                .setView(listView)
                .setPositiveButton(android.R.string.ok, null)
                .setNeutralButton(R.string.customctrl_layer_add, null)
                .create();
        // Keep the list open after adding a layer
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(v -> openEditDialog(-1)));
        dialog.show();
    }

    /**
     * Open the layer settings
     * @param index index of the layer to edit, or -1 to create a new layer
     */
    private void openEditDialog(int index) {
        List<ControlLayer> layers = mControlLayout.getLayers();
        boolean isNew = index < 0;
        ControlLayer layer = isNew
                ? new ControlLayer(mContext.getString(R.string.customctrl_layer_default_name, layers.size() + 1))
                : layers.get(index);

        int padding = (int) Tools.dpToPx(16);
        LinearLayout container = new LinearLayout(mContext);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(padding, padding / 2, padding, 0);

        EditText nameEditText = new EditText(mContext);
        nameEditText.setSingleLine();
        nameEditText.setHint(R.string.global_name);
        nameEditText.setText(layer.name);
        container.addView(nameEditText);

        CheckBox inGameCheckbox = new CheckBox(mContext);
        inGameCheckbox.setText(R.string.customctrl_visibility_ingame);
        inGameCheckbox.setChecked(layer.displayInGame);
        container.addView(inGameCheckbox);

        CheckBox inMenuCheckbox = new CheckBox(mContext);
        inMenuCheckbox.setText(R.string.customctrl_visibility_in_menus);
        inMenuCheckbox.setChecked(layer.displayInMenu);
        container.addView(inMenuCheckbox);

        AlertDialog.Builder builder = new AlertDialog.Builder(mContext)
                .setTitle(isNew ? R.string.customctrl_layer_add : R.string.customctrl_layer_edit)
                .setView(container)
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(android.R.string.cancel, null);
        if(!isNew && layers.size() > 1) builder.setNeutralButton(R.string.global_delete, null);

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String name = nameEditText.getText().toString().trim();
                if(name.isEmpty()) {
                    nameEditText.setError(mContext.getString(R.string.global_error_field_empty));
                    return;
                }
                layer.name = name;
                layer.displayInGame = inGameCheckbox.isChecked();
                layer.displayInMenu = inMenuCheckbox.isChecked();
                if(isNew) mControlLayout.addLayer(layer);
                mControlLayout.onLayerChanged();
                mAdapter.notifyDataSetChanged();
                dialog.dismiss();
            });
            if(!isNew && layers.size() > 1) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                    dialog.dismiss();
                    openDeleteDialog(index);
                });
            }
        });
        dialog.show();
    }

    private void openDeleteDialog(int index) {
        List<ControlLayer> layers = mControlLayout.getLayers();
        ControlLayer layer = layers.get(index);
        int controlCount = mControlLayout.getLayout().countLayerControls(index);

        if(controlCount == 0) {
            mControlLayout.removeLayer(index, false);
            mAdapter.notifyDataSetChanged();
            return;
        }

        ControlLayer targetLayer = layers.get(index == 0 ? 1 : index - 1);
        new AlertDialog.Builder(mContext)
                .setTitle(R.string.customctrl_layer_delete)
                .setMessage(mContext.getString(R.string.customctrl_layer_delete_message, layer.name, controlCount))
                .setPositiveButton(R.string.customctrl_layer_delete_controls, (d, w) -> {
                    mControlLayout.removeLayer(index, false);
                    mAdapter.notifyDataSetChanged();
                })
                .setNeutralButton(mContext.getString(R.string.customctrl_layer_move_controls, targetLayer.name), (d, w) -> {
                    mControlLayout.removeLayer(index, true);
                    mAdapter.notifyDataSetChanged();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private String buildSummary(ControlLayer layer, int index) {
        List<String> parts = new ArrayList<>(4);
        if(index == mControlLayout.getActiveLayer()) parts.add(mContext.getString(R.string.customctrl_layer_editing));
        if(!layer.visible) {
            parts.add(mContext.getString(R.string.customctrl_layer_hidden));
        } else if(!layer.displayInGame && !layer.displayInMenu) {
            parts.add(mContext.getString(R.string.customctrl_layer_never_shown));
        } else {
            if(layer.displayInGame) parts.add(mContext.getString(R.string.customctrl_visibility_ingame));
            if(layer.displayInMenu) parts.add(mContext.getString(R.string.customctrl_visibility_in_menus));
        }
        parts.add(mContext.getString(R.string.customctrl_layer_control_count, mControlLayout.getLayout().countLayerControls(index)));
        return android.text.TextUtils.join(" · ", parts);
    }

    private class LayerAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return mControlLayout.getLayers().size();
        }

        @Override
        public ControlLayer getItem(int position) {
            return mControlLayout.getLayers().get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if(convertView == null) {
                convertView = LayoutInflater.from(mContext).inflate(R.layout.item_control_layer, parent, false);
            }
            ControlLayer layer = getItem(position);

            RadioButton activeRadio = convertView.findViewById(R.id.layer_active_radio);
            TextView nameTextView = convertView.findViewById(R.id.layer_name_textview);
            TextView summaryTextView = convertView.findViewById(R.id.layer_summary_textview);
            CheckBox visibleCheckbox = convertView.findViewById(R.id.layer_visible_checkbox);
            ImageView editButton = convertView.findViewById(R.id.layer_edit_button);

            activeRadio.setChecked(position == mControlLayout.getActiveLayer());
            nameTextView.setText(layer.name);
            summaryTextView.setText(buildSummary(layer, position));

            visibleCheckbox.setOnCheckedChangeListener(null);
            visibleCheckbox.setChecked(layer.visible);
            visibleCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                layer.visible = isChecked;
                mControlLayout.onLayerChanged();
                notifyDataSetChanged();
            });

            editButton.setOnClickListener(v -> openEditDialog(position));
            return convertView;
        }
    }
}
