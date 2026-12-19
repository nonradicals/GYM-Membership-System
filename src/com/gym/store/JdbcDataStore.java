package com.gym.store;

import com.gym.core.GymSystem;
import com.gym.dao.AdminDAO;
import com.gym.dao.AttendanceDAO;
import com.gym.dao.MemberDAO;
import com.gym.dao.PaymentDAO;
import com.gym.dao.SessionDAO;
import com.gym.dao.TrainerDAO;
import com.gym.db.DatabaseConnection;
import com.gym.db.DatabaseInitializer;
import com.gym.exception.DataAccessException;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.model.Payment;
import com.gym.model.Session;
import com.gym.model.SessionStatus;
import com.gym.model.Trainer;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JdbcDataStore implements GymDataStore {
    private final DatabaseConnection db = DatabaseConnection.getInstance();
    private final MemberDAO memberDAO = new MemberDAO();
    private final TrainerDAO trainerDAO = new TrainerDAO();
    private final AdminDAO adminDAO = new AdminDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final SessionDAO sessionDAO = new SessionDAO();
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();

    @FunctionalInterface
    private interface SqlWork {
        void run(Connection conn) throws SQLException;
    }

    private void execute(String action, SqlWork work) {
        try {
            work.run(db.getConnection());
        } catch (SQLException e) {
            throw new DataAccessException("Could not " + action + ": " + e.getMessage(), e);
        }
    }

    // Runs several statements as one unit: all are committed, or all are rolled back.
    private void inTransaction(String action, SqlWork work) {
        try {
            Connection conn = db.getConnection();
            conn.setAutoCommit(false);
            try {
                work.run(conn);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not " + action + ": " + e.getMessage(), e);
        }
    }

    @Override
    public String getDescription() { return "Connected to Supabase (PostgreSQL)"; }

    @Override
    public void loadInto(GymSystem system) {
        try {
            Connection conn = db.getConnection();
            DatabaseInitializer.initialize(conn);

            system.getAdmins().addAll(adminDAO.findAll(conn));

            Map<String, Trainer> trainers = new LinkedHashMap<>();
            for (Trainer t : trainerDAO.findAll(conn)) {
                trainers.put(t.getId(), t);
                system.addTrainer(t);
            }

            Map<String, Member> members = new LinkedHashMap<>();
            for (Member m : memberDAO.findAll(conn)) {
                members.put(m.getId(), m);
                system.addMember(m);
            }

            paymentDAO.loadInto(conn, members);
            for (Session s : sessionDAO.findAll(conn, members, trainers)) {
                system.restoreSession(s);
            }
            for (AttendanceRecord r : attendanceDAO.findAll(conn, members)) {
                system.restoreAttendance(r);
            }
        } catch (SQLException | IOException e) {
            throw new DataAccessException("Could not load data from the database: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateProfile(Member member) {
        execute("edit the member", conn -> memberDAO.updateProfile(conn, member));
    }

    @Override
    public void saveNewMember(Member member) {
        execute("save the new member", conn -> memberDAO.insert(conn, member));
    }

    @Override
    public void savePayment(Member member, Payment payment) {
        inTransaction("save the payment", conn -> {
            paymentDAO.insert(conn, member.getId(), payment);
            memberDAO.updateMembership(conn, member);
        });
    }

    @Override
    public void deleteMember(Member member, List<Session> sessionsToRelease) {
        inTransaction("delete the member", conn -> {
            for (Session s : sessionsToRelease) {
                trainerDAO.insertSlot(conn, s.getTrainer().getId(), s.getSlot());
            }
            memberDAO.delete(conn, member.getId());
        });
    }

    @Override
    public void saveAttendance(AttendanceRecord record) {
        execute("save the check-in", conn -> attendanceDAO.insert(conn, record));
    }

    @Override
    public void saveBooking(Session session) {
        inTransaction("save the booking", conn -> {
            sessionDAO.insert(conn, session);
            trainerDAO.deleteSlot(conn, session.getTrainer().getId(), session.getSlot());
        });
    }

    @Override
    public void updateSessionStatus(Session session, SessionStatus newStatus) {
        inTransaction("update the session", conn -> {
            sessionDAO.updateStatus(conn, session.getSessionId(), newStatus);
            if (newStatus == SessionStatus.CANCELLED) {
                trainerDAO.insertSlot(conn, session.getTrainer().getId(), session.getSlot());
            }
        });
    }

    @Override
    public void addSlot(Trainer trainer, String slot) {
        execute("add the slot", conn -> trainerDAO.insertSlot(conn, trainer.getId(), slot));
    }

    @Override
    public void removeSlot(Trainer trainer, String slot) {
        execute("remove the slot", conn -> trainerDAO.deleteSlot(conn, trainer.getId(), slot));
    }

    @Override
    public void saveNotification(Trainer trainer, String message) {
        execute("save the notification", conn -> trainerDAO.insertNotification(conn, trainer.getId(), message));
    }
}
