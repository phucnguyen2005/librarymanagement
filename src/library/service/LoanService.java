package library.service;

import library.dao.BookCopyDAO;
import library.dao.LoanDAO;
import library.dao.LoanDetailDAO;
import library.exception.FileProcessingException;
import library.model.Loan;
import library.model.LoanDetail;
import java.time.LocalDateTime;
import java.util.List;

public class LoanService {

    private LoanDAO loanDAO = new LoanDAO();
    private LoanDetailDAO detailDAO = new LoanDetailDAO();
    private BookCopyDAO copyDAO = new BookCopyDAO();

    // 2. Khởi tạo LogService để sử dụng
    private LogService logService = new LogService();

    // Áp dụng Đa hình: Khai báo Interface, khởi tạo Class thực thi
    private IFeePolicy feePolicy = new StandardFeePolicy();

    public boolean borrowBook(long memberId, long copyId, long staffId) {
        Loan loan = new Loan();
        loan.setMemberId(memberId);
        loan.setStaffId(staffId);
        loan.setLoanDate(LocalDateTime.now());
        loan.setDueDate(LocalDateTime.now().plusDays(14));
        loan.setStatus("Borrowed");

        // Gọi phương thức tính phí qua Interface (Đa hình)
        loan.setFee(feePolicy.calculateFee());

        loan.setPaid("No");

        long loanId = loanDAO.createLoan(loan);
        if (loanId == -1) return false;

        boolean okDetail = detailDAO.createDetail(loanId, copyId);
        boolean okCopy = copyDAO.updateStatus(copyId, "Borrowed");

        // 3. Ghi log nếu mượn thành công
        if (okDetail && okCopy) {
            try {
                String msg = "MƯỢN THÀNH CÔNG: Member " + memberId +
                        " mượn Copy " + copyId + " (LoanID: " + loanId + ")";
                logService.writeLog(msg);
            } catch (FileProcessingException e) {
                e.printStackTrace(); // Log lỗi ra console nếu không ghi được file
            }
            return true;
        }

        return false;
    }

    public boolean returnBook(long loanId, long copyId) {
        boolean updateLoan = loanDAO.updateReturn(loanId, LocalDateTime.now());
        boolean updateCopy = copyDAO.updateStatus(copyId, "Available");

        // 4. Ghi log nếu trả thành công
        if (updateLoan && updateCopy) {
            try {
                String msg = "TRẢ THÀNH CÔNG: Loan " + loanId +
                        " trả lại Copy " + copyId;
                logService.writeLog(msg);
            } catch (FileProcessingException e) {
                e.printStackTrace();
            }
            return true;
        }

        return false;
    }

    public List<LoanDetail> getLoanHistory(long memberId) {
        return detailDAO.getHistoryByMemberId(memberId);
    }
}
