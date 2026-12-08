package animetd.gui;

import animetd.data.Inventory;
import animetd.data.PlayerProfile;
import animetd.data.Team;
import animetd.entity.UnitLine;
import animetd.entity.UnitType;
import animetd.sound.SoundManager;
import animetd.util.ResourceLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Team and Inventory management screen.
 *
 * <p>Displays the 4 active team slots (one per {@link UnitLine}) at the top and all 16
 * unit types below. Owned units can be equipped into their line's slot, automatically
 * saving the player's profile.</p>
 */
public class TeamScene extends BaseScene {

    private HBox teamSlotsBox;
    private GridPane inventoryGrid;
    private Label ownedCountLabel;
    private Label feedbackLabel;

    /**
     * Creates the team management screen.
     *
     * @param sceneManager the manager that shows this screen
     */
    public TeamScene(SceneManager sceneManager) {
        super(sceneManager);
    }

    @Override
    protected void build() {
        setBackgroundImage(MainMenuScene.BACKGROUND);

        BorderPane layout = new BorderPane();
        layout.setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);

        // Top bar
        Button backBtn = createActionButton("← Back", () -> getSceneManager().switchTo(SceneId.MAIN_MENU));
        Label title = new Label("TEAM & INVENTORY");
        title.getStyleClass().add("screen-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        ownedCountLabel = new Label();
        ownedCountLabel.getStyleClass().add("badge-pill");
        Button summonShortcut = createActionButton("Go to Summon →",
                () -> getSceneManager().switchTo(SceneId.SUMMON));

        HBox topBar = new HBox(16, backBtn, title, spacer, ownedCountLabel, summonShortcut);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);
        layout.setTop(topBar);

        // Main content
        VBox content = new VBox(14);
        content.setPadding(new Insets(14, 28, 16, 28));

        HBox teamHeaderRow = new HBox(16);
        teamHeaderRow.setAlignment(Pos.CENTER_LEFT);
        Label activeHeader = new Label("ACTIVE TEAM (4 CLASS SLOTS)");
        activeHeader.getStyleClass().add("section-title");
        feedbackLabel = new Label("");
        feedbackLabel.setStyle("-fx-text-fill: #8ef5a8; -fx-font-size: 13px; -fx-font-weight: bold;");
        teamHeaderRow.getChildren().addAll(activeHeader, feedbackLabel);

        teamSlotsBox = new HBox(18);
        teamSlotsBox.setAlignment(Pos.CENTER);

        Label invHeader = new Label("UNIT ROSTER (OWNED & LOCKED)");
        invHeader.getStyleClass().add("section-title");

        inventoryGrid = new GridPane();
        inventoryGrid.setHgap(14);
        inventoryGrid.setVgap(12);
        inventoryGrid.setAlignment(Pos.CENTER);

        ScrollPane scroll = new ScrollPane(inventoryGrid);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);
        scroll.setPrefViewportHeight(375);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        content.getChildren().addAll(teamHeaderRow, teamSlotsBox, invHeader, scroll);
        layout.setCenter(content);

        getRoot().getChildren().add(layout);
    }

    @Override
    public void onEnter() {
        AppContext ctx = getContext();
        if (ctx != null) {
            ctx.getSoundManager().playBgm(SoundManager.BgmTrack.MENU);
            feedbackLabel.setText("");
            refresh(ctx);
        }
    }

    private void refresh(AppContext ctx) {
        PlayerProfile profile = ctx.getProfile();
        Inventory inv = profile.getInventory();
        Team team = profile.getTeam();

        ownedCountLabel.setText("Owned: " + inv.getOwned().size() + " / " + UnitType.values().length);

        // Active team slots
        teamSlotsBox.getChildren().clear();
        for (UnitLine line : UnitLine.values()) {
            UnitType equipped = team.get(line);
            teamSlotsBox.getChildren().add(createTeamSlotCard(line, equipped));
        }

        // Inventory grid: 4 columns (one per line) x 4 rows (rarities)
        inventoryGrid.getChildren().clear();
        UnitLine[] lines = UnitLine.values();
        for (int col = 0; col < lines.length; col++) {
            UnitLine line = lines[col];
            int row = 0;
            for (UnitType type : UnitType.values()) {
                if (type.getLine() != line) {
                    continue;
                }
                boolean owned = inv.owns(type);
                boolean equipped = team.contains(type);
                inventoryGrid.add(createInventoryCard(ctx, type, owned, equipped), col, row++);
            }
        }
    }

    private HBox createTeamSlotCard(UnitLine line, UnitType equipped) {
        String rarityColor = rarityColorHex(equipped.getRarity());
        HBox card = new HBox(12);
        card.getStyleClass().add("panel-card");
        card.setStyle("-fx-border-color: " + rarityColor + "; -fx-border-width: 2.5;");
        card.setPrefWidth(285);
        card.setPrefHeight(96);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setAlignment(Pos.CENTER_LEFT);

        ImageView icon = new ImageView(ResourceLoader.getImage(ResourceLoader.spritePath(equipped.getSpriteKey())));
        icon.setFitWidth(68);
        icon.setFitHeight(68);
        icon.setPreserveRatio(true);

        Label slotTag = new Label(line.name() + " SLOT");
        slotTag.setStyle("-fx-text-fill: #9fb0ff; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label name = new Label(equipped.getDisplayName());
        name.setStyle("-fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold;");

        Label rarity = new Label(equipped.getRarity().name() + "  •  $" + equipped.getCost()
                + "  •  DMG " + equipped.getDamage());
        rarity.setStyle("-fx-text-fill: " + rarityColor + "; -fx-font-size: 12px; -fx-font-weight: bold;");

        VBox info = new VBox(3, slotTag, name, rarity);
        info.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(icon, info);
        return card;
    }

    private HBox createInventoryCard(AppContext ctx, UnitType type, boolean owned, boolean equipped) {
        String rarityColor = rarityColorHex(type.getRarity());
        HBox card = new HBox(10);
        card.getStyleClass().add("unit-card");
        card.setPrefWidth(285);
        card.setPrefHeight(84);
        card.setAlignment(Pos.CENTER_LEFT);
        if (equipped) {
            card.setStyle("-fx-border-color: #ffd97d; -fx-border-width: 2.5; "
                    + "-fx-background-color: rgba(54, 46, 112, 0.96);");
        } else if (owned) {
            card.setStyle("-fx-border-color: " + rarityColor + "; -fx-border-width: 1.8;");
        } else {
            card.setOpacity(0.45);
        }

        ImageView icon = new ImageView(ResourceLoader.getImage(ResourceLoader.spritePath(type.getSpriteKey())));
        icon.setFitWidth(58);
        icon.setFitHeight(58);
        icon.setPreserveRatio(true);

        Label name = new Label(type.getDisplayName());
        name.setStyle("-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;");

        Label rarity = new Label(type.getRarity().name());
        rarity.setStyle("-fx-text-fill: " + rarityColor + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label stats = new Label("$" + type.getCost() + " | DMG " + type.getDamage());
        stats.setStyle("-fx-text-fill: #c8d2ff; -fx-font-size: 12px;");

        VBox info = new VBox(2, name, rarity, stats);
        info.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button btn = new Button(equipped ? "EQUIPPED" : (owned ? "EQUIP" : "LOCKED"));
        btn.getStyleClass().add(equipped ? "gold-button" : "action-button");
        btn.setStyle(btn.getStyle() + "; -fx-font-size: 12px; -fx-padding: 6 10;");
        btn.setDisable(!owned || equipped);
        btn.setOnAction(e -> {
            playClickSound();
            ctx.getProfile().setTeamMember(type.getLine(), type);
            ctx.saveProfile();
            feedbackLabel.setText("Equipped " + type.getDisplayName() + " into " + type.getLine() + " slot!");
            refresh(ctx);
        });

        card.getChildren().addAll(icon, info, btn);
        return card;
    }
}
