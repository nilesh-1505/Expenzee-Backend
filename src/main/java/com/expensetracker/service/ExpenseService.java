package com.expensetracker.service;

import com.expensetracker.dao.ExpenseDao;
import com.expensetracker.model.Expense;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ExpenseService {

    private final ExpenseDao expenseDao;

    public ExpenseService(ExpenseDao expenseDao) {
        this.expenseDao = expenseDao;
    }

    public List<Expense> getAllExpenses() {
        return expenseDao.findAll();
    }

    public Optional<Expense> getExpenseById(Long id) {
        return expenseDao.findById(id);
    }

    public Expense createExpense(Expense expense) {
        validateExpense(expense);
        return expenseDao.save(expense);
    }

    public Optional<Expense> updateExpense(Long id, Expense expense) {
        validateExpense(expense);
        return expenseDao.update(id, expense);
    }

    public boolean deleteExpense(Long id) {
        return expenseDao.deleteById(id);
    }

    public Map<String, Object> getExpenseSummary() {
        return expenseDao.getSummary();
    }

    private void validateExpense(Expense expense) {
        if (expense.getTitle() == null || expense.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Title is required");
        }
        if (expense.getAmount() == null || expense.getAmount().doubleValue() <= 0) {
            throw new IllegalArgumentException("Amount must be a positive number");
        }
        if (expense.getCategory() == null || expense.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Category is required");
        }
        if (expense.getDate() == null) {
            throw new IllegalArgumentException("Date is required");
        }
    }
}
