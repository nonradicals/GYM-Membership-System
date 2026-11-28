package com.gym.ui;

import com.gym.model.Admin;
import com.gym.model.Member;
import com.gym.model.Trainer;

public interface Navigator {
    void showLogin();
    void showMemberDashboard(Member member);
    void showTrainerDashboard(Trainer trainer);
    void showAdminDashboard(Admin admin);
}
