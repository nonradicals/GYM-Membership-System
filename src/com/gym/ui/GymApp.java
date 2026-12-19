package com.gym.ui;

import com.gym.facade.GymFacade;
import com.gym.model.Admin;
import com.gym.model.Member;
import com.gym.model.Trainer;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class GymApp extends Application implements Navigator {
    private final GymFacade facade = new GymFacade();
    private Stage stage;
    private Scene scene;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        stage.setTitle("Gym Membership System");
        stage.setMinWidth(1000);
        stage.setMinHeight(660);
        showLogin();
        stage.show();
    }

    /** One scene for the whole app; only the root changes, so the window keeps its size. */
    private void setRoot(Parent root) {
        Theme.apply(root);
        if (scene == null) {
            scene = new Scene(root, 1180, 740);
            scene.getStylesheets().add(UiHelper.stylesheet());
            stage.setScene(scene);
        } else {
            scene.setRoot(root);
        }
    }

    @Override
    public void showLogin() {
        setRoot(new LoginView(facade, this));
    }

    @Override
    public void showMemberDashboard(Member member) {
        setRoot(new MemberView(facade, this, member));
    }

    @Override
    public void showTrainerDashboard(Trainer trainer) {
        setRoot(new TrainerView(facade, this, trainer));
    }

    @Override
    public void showAdminDashboard(Admin admin) {
        setRoot(new AdminView(facade, this, admin));
    }
}
