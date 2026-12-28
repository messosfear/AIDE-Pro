package io.github.zeroaicy.aide.highlight;

import android.app.ActionBar;
import android.app.AlertDialog;
import android.app.FragmentTransaction;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;
import com.aide.ui.ThemedActionbarActivity;
import io.github.zeroaicy.aide.preference.ZeroAicySetting;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@SuppressWarnings({"deprecation"})
public class HighlightActivity extends ThemedActionbarActivity
                implements
                        AdapterView.OnItemClickListener,
                        ActionBar.TabListener {

        private interface NameCallback {
                void onName(String name);
        }

        @Override
        public void onTabReselected(ActionBar.Tab tab, FragmentTransaction ft) {
                // TODO: Implement this method
        }

        @Override
        public void onTabSelected(ActionBar.Tab tab, FragmentTransaction ft) {
                toggleList("p1".equals(tab.getTag()));
        }

        @Override
        public void onTabUnselected(ActionBar.Tab tab, FragmentTransaction ft) {
                // TODO: Implement this method
        }

        private ListView mListView;

        private ArrayList<ColorKind> list;

        private HighlightAdapter adapter;

        @Override
        public void onCreate(Bundle savedInstanceState) {
                super.onCreate(savedInstanceState);

                mListView = new ListView(this);

                mListView.setDivider(null);
                mListView.setFastScrollEnabled(true);
                setContentView(mListView);

                mListView.setOnItemClickListener(this);

                toggleList(ZeroAicySetting.isLightTheme());
                initActionBar();
                updateTitle();
        }

        private void toggleList(boolean isLight) {
                list = new ArrayList<ColorKind>();
                list.addAll(Arrays.asList(ColorKind.values()));

                if (adapter == null) {
                        adapter = new HighlightAdapter(this, list);
                        adapter.setIsLight(isLight);
                        mListView.setAdapter(adapter);
                } else {
                        adapter.setIsLight(isLight);
                        adapter.setList(list);
                        adapter.notifyDataSetChanged();
                }
        }

        private void initActionBar() {
                ActionBar actionBar = getActionBar();
                actionBar.setDisplayHomeAsUpEnabled(true);

                actionBar.setNavigationMode(ActionBar.NAVIGATION_MODE_TABS);

                actionBar.addTab(actionBar.newTab().setText("Light theme highlighting").setTag("p1").setTabListener(this));

                actionBar.addTab(actionBar.newTab().setText("Dark theme highlighting").setTag("p2").setTabListener(this));

                if (!ZeroAicySetting.isLightTheme()) {
                        actionBar.getTabAt(1).select();
                } else {
                        actionBar.getTabAt(0).select();
                }
        }

        private void updateTitle() {
                ActionBar actionBar = getActionBar();
                if (actionBar == null) {
                        return;
                }
                actionBar.setTitle(getIntent().getCharSequenceExtra("title"));
                ColorScheme scheme = CodeTheme.getActiveScheme();
                actionBar.setSubtitle("Color scheme: "
                                + (scheme == null ? ColorScheme.DEFAULT_NAME : scheme.getName()));
        }

        @Override
        public void onItemClick(AdapterView<?> parent, View view, int position, long itemId) {
                final ColorKind colorKind = adapter.getItem(position);

                // 编辑后回调 返回结果 颜色值 以及可能的 字体值
                final ColorKindEditDialog colorKindEditDialog = new ColorKindEditDialog(this,
                                colorKind.getColor(this, adapter.isLight()));

                colorKindEditDialog.setHexValueEnabled(true);
                colorKindEditDialog.setAlphaSliderVisible(true);

                if (colorKind.hasTypefaceStyle()) {
                        colorKindEditDialog.setTypefaceStyleEditEnabled(true);
                        colorKindEditDialog.setTypefaceStyleValue(colorKind.getTypefaceStyle());

                }

                colorKindEditDialog.setButton(DialogInterface.BUTTON_POSITIVE, getString(android.R.string.ok),
                                new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface dialog, int which) {
                                                // 保存更改
                                                saveColorKind(colorKindEditDialog, colorKind);
                                        }
                                });
                colorKindEditDialog.show();
        }

        private void saveColorKind(ColorKindEditDialog colorKindEditDialog, ColorKind colorKind) {
                int color = colorKindEditDialog.getColor();
                boolean isLight = this.adapter.isLight();
                colorKind.setCustomColor(color, isLight);
                colorKind.setTypefaceStyle(colorKindEditDialog.getTypefaceStyleValue());

                this.adapter.notifyDataSetInvalidated();
                // 保存到当前配色方案
                ColorScheme scheme = CodeTheme.getActiveScheme();
                boolean createsScheme = scheme == null || scheme.isDefault();
                CodeTheme.save(HighlightActivity.this, colorKind, isLight);
                if (createsScheme) {
                        showToast("Created custom color scheme: " + CodeTheme.getActiveScheme().getName());
                }
                onSchemeChanged();
        }

        @Override
        public boolean onCreateOptionsMenu(Menu menu) {
                SubMenu schemeMenu = menu.addSubMenu("Color schemes");

                ColorScheme activeScheme = CodeTheme.getActiveScheme();
                for (final ColorScheme scheme : CodeTheme.getSchemes()) {
                        MenuItem item = schemeMenu.add(scheme.getName());
                        item.setCheckable(true);
                        item.setChecked(activeScheme != null && activeScheme.getId().equals(scheme.getId()));
                        item.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                                @Override
                                public boolean onMenuItemClick(MenuItem menuItem) {
                                        switchScheme(scheme.getId());
                                        return true;
                                }
                        });
                }

                schemeMenu.add("New color scheme...").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                        @Override
                        public boolean onMenuItemClick(MenuItem menuItem) {
                                showNewSchemeDialog();
                                return true;
                        }
                });
                schemeMenu.add("Rename color scheme...").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                        @Override
                        public boolean onMenuItemClick(MenuItem menuItem) {
                                showRenameSchemeDialog();
                                return true;
                        }
                });
                schemeMenu.add("Delete color scheme").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                        @Override
                        public boolean onMenuItemClick(MenuItem menuItem) {
                                deleteActiveScheme();
                                return true;
                        }
                });

                menu.add("Reset light colors").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                        @Override
                        public boolean onMenuItemClick(MenuItem menuItem) {
                                CodeTheme.restore(true);
                                showToast("Light colors reset (font styles were not reset)");
                                onTabSelected(getActionBar().getSelectedTab(), null);
                                onSchemeChanged();
                                return false;
                        }
                });

                menu.add("Reset dark colors").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                        @Override
                        public boolean onMenuItemClick(MenuItem menuItem) {
                                CodeTheme.restore(false);
                                showToast("Dark colors reset (font styles were not reset)");
                                onTabSelected(getActionBar().getSelectedTab(), null);
                                onSchemeChanged();
                                return false;
                        }
                });
                return super.onCreateOptionsMenu(menu);
        }

        private void switchScheme(String id) {
                if (!CodeTheme.setActiveScheme(id)) {
                        return;
                }
                onSchemeChanged();
                showToast("Color scheme: " + CodeTheme.getActiveScheme().getName());
        }

        private void showNewSchemeDialog() {
                showNameDialog("New color scheme", null, new NameCallback() {
                        @Override
                        public void onName(String name) {
                                CodeTheme.createScheme(name);
                                onSchemeChanged();
                                showToast("Created color scheme: " + name);
                        }
                });
        }

        private void showRenameSchemeDialog() {
                ColorScheme scheme = CodeTheme.getActiveScheme();
                if (scheme == null || scheme.isDefault()) {
                        showToast("The default color scheme cannot be renamed");
                        return;
                }
                showNameDialog("Rename color scheme", scheme.getName(), new NameCallback() {
                        @Override
                        public void onName(String name) {
                                CodeTheme.renameActiveScheme(name);
                                onSchemeChanged();
                        }
                });
        }

        private void deleteActiveScheme() {
                ColorScheme scheme = CodeTheme.getActiveScheme();
                if (scheme == null || scheme.isDefault()) {
                        showToast("The default color scheme cannot be deleted");
                        return;
                }
                final String name = scheme.getName();
                new AlertDialog.Builder(this)
                                .setTitle("Delete color scheme")
                                .setMessage("Delete \"" + name + "\"?")
                                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface dialog, int which) {
                                                CodeTheme.deleteActiveScheme();
                                                onSchemeChanged();
                                                showToast("Deleted color scheme: " + name);
                                        }
                                })
                                .setNegativeButton(android.R.string.cancel, null)
                                .show();
        }

        private void showNameDialog(String title, String initialName, final NameCallback callback) {
                final EditText input = new EditText(this);
                input.setSingleLine(true);
                input.setInputType(InputType.TYPE_CLASS_TEXT);
                if (initialName != null) {
                        input.setText(initialName);
                        input.setSelection(initialName.length());
                }

                new AlertDialog.Builder(this)
                                .setTitle(title)
                                .setView(input)
                                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface dialog, int which) {
                                                String name = input.getText().toString().trim();
                                                if (name.length() == 0) {
                                                        showToast("Enter a name");
                                                        return;
                                                }
                                                callback.onName(name);
                                        }
                                })
                                .setNegativeButton(android.R.string.cancel, null)
                                .show();
        }

        private void onSchemeChanged() {
                updateTitle();
                invalidateOptionsMenu();
                if (adapter != null) {
                        adapter.notifyDataSetInvalidated();
                }
        }

        public void showToast(String msg) {
                Toast.makeText(HighlightActivity.this, msg, Toast.LENGTH_SHORT).show();
        }


	/* @Override
	 public boolean onCreateOptionsMenu2(Menu menu) {
	 //SubMenu sm = menu.addSubMenu("还原": "Restore");
	 Menu sm = menu;
	 sm.add("Reset").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener(){
	
	 @Override
	 public boolean onMenuItemClick(MenuItem p1) {
	 CodeTheme.restore();
	 onTabSelected(getActionBar().getSelectedTab(), null);
	 //isDataChangeed  =  true;
	 //Toasty.success("已还原至默认").show();
	
	 return false;
	 }
	 });
	
	
	
	 sm.add("Reset light/dark").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener(){
	
	 @Override
	 public boolean onMenuItemClick(MenuItem p1) {
	 SharedPreferences sp = HighlightUtils.getHSp();
	 SharedPreferences.Editor edit = sp.edit();
	 edit.clear();
	 for (Color color:HighlightUtils.getHighlightColor().values()) {
	 edit.putString(HighlightUtils.getSpKey(color.name, true), color.lightColor);
	 edit.putString(HighlightUtils.getSpKey(color.name, false), color.darkColor);
	 }
	
	 edit.commit();
	
	 onTabSelected(getActionBar().getSelectedTab(), null);
	
	 isDataChangeed  =  true;
	 //Toasty.success("已还原至默认": "Reset to default").show();
	
	 return false;
	 }
	 });
	
	
	
	 sm.add("Copy configuration": "Copy configuration").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener(){
	
	 @Override
	 public boolean onMenuItemClick(MenuItem p1) {
	 StringBuffer sb  =  new StringBuffer();
	 sb.append(AppTheme.getThemeCode());
	 for (Item item : list) {
	 sb.append(";");
	 sb.append(compresscolor(item.getColor(true)));
	 sb.append(",");
	 sb.append(compresscolor(item.getColor(false)));
	 }
	 Utils.copyToClipboard(EncodeUtils.base64Encode2String(Utils.gzip(sb.toString().getBytes())));
	 return false;
	 }
	
	 private String compresscolor(String color) {
	 if (color.length()  ==  9 && color.toLowerCase().startsWith("#ff")) {
	 return color.substring(3);
	 }
	 return color
	 ;
	 }
	 });
	
	
	 sm.add("Import configuration": "Import configuration").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener(){
	
	 @Override
	 public boolean onMenuItemClick(MenuItem p1) {
	 LinearLayout view  =  new LinearLayout(HighlightActivity.this);
	 view.setOrientation(view.VERTICAL);
	 view.setPadding(
	 SizeUtils.dp2px(24), SizeUtils.dp2px(10), SizeUtils.dp2px(24), SizeUtils.dp2px(16));
	 final EditText input  =  new EditText(HighlightActivity.this);
	 view.addView(input, -1, -2);
	
	
	 final AlertDialog dialog  = 
	 new AlertDialog.Builder(HighlightActivity.this)
	 .setTitle(p1.getTitle())
	 .setView(view)
	 .setPositiveButton("Import": "Import", null)
	 .setNegativeButton(android.R.string.cancel, null)
	 .create();
	 dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
	 dialog.show();
	
	 input.addTextChangedListener(new TextWatcher(){
	
	 @Override
	 public void beforeTextChanged(CharSequence s, int start, int count, int after) {
	
	 }
	
	 @Override
	 public void onTextChanged(CharSequence s, int start, int before, int count) {
	 dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(input.length()! =  0);
	 }
	
	 @Override
	 public void afterTextChanged(Editable s) {
	
	 }
	 });
	
	 dialog.getButton(AlertDialog.BUTTON_POSITIVE).set
	 (new View.OnClickListener() {
	
	 @Override
	 public void onClick(View view) {
	 dialog.dismiss();
	 try {
	 String data  =  ConvertUtils.bytes2String(Utils.ungzip(EncodeUtils.base64Decode(input.getText().toString())));
	
	 String[] split  =  data.split(";");
	 String themeCode  =  split[0];
	
	 SharedPreferences sp = HighlightUtils.getHSp();
	 SharedPreferences.Editor edit = sp.edit();
	
	 int offset  =  1;
	 for (int i  =  offset; i < split.length; i++) {
	 try {
	 String[] colors  =  split[i].split(",");
	
	 edit.putString(list.get(i - offset).getSpKey(true), decompresscolor(colors[0]));
	 edit.putString(list.get(i - offset).getSpKey(false), decompresscolor(colors[1]));
	 }
	 catch (Throwable e) {}
	 }
	
	 edit.commit();
	 onTabSelected(getActionBar().getSelectedTab(), null);
	 isDataChangeed  =  true;
	 }
	 catch (Throwable e) {
	 Utils.showExDialog(HighlightActivity.this, e);
	 }
	
	 }
	
	 private String decompresscolor(String color) {
	 if (!color.startsWith("#")) {
	 return "#" + color;
	 }
	 return color
	 ;
	 }
	
	
	 });
	
	 input.setText("");
	
	
	 return false;
	 }
	 });
	
	 return super.onCreateOptionsMenu(menu);
	 }//*/

	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		switch (item.getItemId()) {
			case android.R.id.home :
				finish();
				//if (!from_main) overridePendingTransition(0, 0);

				break;
		}
		return super.onOptionsItemSelected(item);
	}

	@Override
	public void onBackPressed() {
		if (getActionBar().getTabCount() >= 2) {
			if (getActionBar().getSelectedTab().getTag().equals("p2")) {
				getActionBar().getTabAt(0).select();
				return;
			}
		}

		super.onBackPressed();
		// overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out);
		// if (!from_main)overridePendingTransition(0, 0);

	}
	private boolean isDataChangeed = false;
	@Override
	protected void onDestroy() {
		super.onDestroy();
		if (isDataChangeed) {
			//AIDEUtils.getAIDEEditorPager().Zo();
			//AIDEUtils.getMainActivity().setEditorBackground();
		}
	}

}

