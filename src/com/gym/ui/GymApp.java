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

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        stage.setTitle("Gym Membership System");
        showLogin();
        stage.show();
    }

    private void setRoot(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(GymApp.class.getResource("style.css").toExternalForm());
        stage.setScene(scene);
    }

    @Override
    public void showLogin() {
        setRoot(new LoginView(facade, this), 480, 420);
    }

    @Override
    public void showMemberDashboard(Member member) {
        setRoot(new MemberView(facade, this, member), 760, 540);
    }

    @Override
    public void showTrainerDashboard(Trainer trainer) {
        setRoot(new TrainerView(facade, this, trainer), 760, 540);
    }

    @Override
    public void showAdminDashboard(Admin admin) {
        setRoot(new AdminView(facade, this, admin), 820, 560);
    }
}
