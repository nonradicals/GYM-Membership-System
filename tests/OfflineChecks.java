import com.gym.exception.AuthenticationException;
import com.gym.facade.GymFacade;
import com.gym.model.SessionStatus;
import java.nio.file.Files;
import java.nio.file.Path;

/** Run from a disposable directory with the demo accounts and no database configuration. */
public class OfflineChecks {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Path demo = Path.of("demo-accounts.txt");
        check(!Files.exists(Path.of("db.properties")) && !Files.exists(Path.of("local-accounts.txt")),
                "Use a clean temporary directory");
        String original = Files.readString(demo);
        GymFacade gym = new GymFacade();
        int count = 0;
        for (String line : original.lines().toList()) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] fields = line.split("[|]");
            var user = gym.login(fields[0].trim(), fields[1].trim(), fields[2].trim());
            check(user.getId().equals(fields[3].trim()), "Demo login");
            count++;
        }
        check(count == 6, "Expected six accounts");
        var member = gym.getMembers().get(0);
        var expiry = member.getMembershipPlan().getEndDate();
        var trainer = gym.getTrainers().get(0);
        String slot = trainer.getAvailability().get(0);
        var request = gym.bookSession(member, trainer, slot);
        check(!trainer.getAvailability().contains(slot), "Slot should be reserved");
        gym.declineSession(request);
        check(request.getStatus() == SessionStatus.CANCELLED && trainer.getAvailability().contains(slot),
                "Decline should release slot");
        try {
            gym.confirmSession(request);
            throw new AssertionError("Cancelled request accepted");
        } catch (IllegalStateException expected) { }
        var next = gym.bookSession(member, trainer, slot);
        gym.confirmSession(next);
        check(next.getStatus() == SessionStatus.CONFIRMED, "Confirmation");
        try {
            gym.editMember(member, "Test", gym.getMembers().get(1).getEmail(), "09123456789", "Annual");
            throw new AssertionError("Duplicate email accepted");
        } catch (IllegalArgumentException expected) { }
        gym.editMember(member, "Test, Member", "test@example.org", "09123456789", "Annual");
        check(member.getMembershipPlan().getEndDate().equals(expiry), "Edit changed expiry");
        check(next.getMember().getName().equals("Test, Member"), "Booking lost member reference");
        var payment = gym.payMembership(member, gym.getPricingOptions().get(0));
        check(payment.getPaymentId().equals("PAY003"), "Payment ID");
        check(gym.receiptFor(member, payment).contains("PAY003"), "Receipt");
        gym.checkIn(member);
        check(gym.exportMembersCsv().contains("\"Test, Member\""), "Quoted CSV");
        check(gym.exportAttendanceCsv().contains("Test, Member"), "Attendance CSV");
        check(gym.exportPaymentsCsv().contains("PAY003"), "Payments CSV");
        var added = gym.registerMemberWithLogin("Sample", "sample@example.org", "09123456789",
                "Monthly", "sample", "sample123", "sample123");
        check(Files.readString(demo).equals(original), "Registration changed demo accounts");
        check(new GymFacade().login("Member", "sample", "sample123") == added, "Local login");
        gym.deleteMember(added);
        try {
            gym.login("Member", "sample", "sample123");
            throw new AssertionError("Deleted account accepted");
        } catch (AuthenticationException expected) { }
        for (int i = 0; i < 4; i++) {
            try {
                gym.login("Member", "juan", i == 3 ? "juan123" : "wrong");
                throw new AssertionError("Lockout failed");
            } catch (AuthenticationException expected) {
                if (i == 3) check(expected.getMessage().contains("seconds"), "Lockout message");
            }
        }
        System.out.println("Offline checks passed.");
    }
}
