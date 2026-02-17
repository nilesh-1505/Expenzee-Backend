package com.expensetracker.dao;

import com.expensetracker.model.Expense;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class ExpenseDao {

    private final JdbcTemplate jdbcTemplate;

    // Row mapper to convert ResultSet rows into Expense objects
    private final RowMapper<Expense> expenseRowMapper = (rs, rowNum) -> {
        Expense expense = new Expense();
        expense.setId(rs.getLong("id"));
        expense.setTitle(rs.getString("title"));
        expense.setAmount(rs.getBigDecimal("amount"));
        expense.setCategory(rs.getString("category"));
        expense.setDate(rs.getDate("date").toLocalDate());
        expense.setDescription(rs.getString("description"));
        expense.setCreatedAt(
                rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);
        expense.setUpdatedAt(
                rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null);
        return expense;
    };

    public ExpenseDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ==================== CRUD Operations ====================

    /**
     * Retrieve all expenses ordered by date descending
     */
    public List<Expense> findAll() {
        String sql = "SELECT * FROM expenses ORDER BY date DESC, id DESC";
        return jdbcTemplate.query(sql, expenseRowMapper);
    }

    /**
     * Retrieve a single expense by ID
     */
    public Optional<Expense> findById(Long id) {
        String sql = "SELECT * FROM expenses WHERE id = ?";
        List<Expense> results = jdbcTemplate.query(sql, expenseRowMapper, id);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    /**
     * Insert a new expense and return the generated ID
     */
    public Expense save(Expense expense) {
        String sql = "INSERT INTO expenses (title, amount, category, date, description) VALUES (?, ?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, expense.getTitle());
            ps.setBigDecimal(2, expense.getAmount());
            ps.setString(3, expense.getCategory());
            ps.setDate(4, Date.valueOf(expense.getDate()));
            ps.setString(5, expense.getDescription());
            return ps;
        }, keyHolder);

        Number generatedKey = keyHolder.getKey();
        if (generatedKey != null) {
            expense.setId(generatedKey.longValue());
        }
        return findById(expense.getId()).orElse(expense);
    }

    /**
     * Update an existing expense
     */
    public Optional<Expense> update(Long id, Expense expense) {
        String sql = "UPDATE expenses SET title = ?, amount = ?, category = ?, date = ?, description = ? WHERE id = ?";

        int rowsAffected = jdbcTemplate.update(sql,
                expense.getTitle(),
                expense.getAmount(),
                expense.getCategory(),
                Date.valueOf(expense.getDate()),
                expense.getDescription(),
                id);

        if (rowsAffected > 0) {
            return findById(id);
        }
        return Optional.empty();
    }

    /**
     * Delete an expense by ID
     */
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM expenses WHERE id = ?";
        int rowsAffected = jdbcTemplate.update(sql, id);
        return rowsAffected > 0;
    }

    // ==================== Summary / Analytics ====================

    /**
     * Get summary statistics for expenses
     */
    public Map<String, Object> getSummary() {
        Map<String, Object> summary = new HashMap<>();

        // Total amount
        BigDecimal totalAmount = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM expenses", BigDecimal.class);
        summary.put("totalAmount", totalAmount);

        // Total count
        Integer totalCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM expenses", Integer.class);
        summary.put("totalCount", totalCount);

        // Average amount
        BigDecimal avgAmount = jdbcTemplate.queryForObject(
                "SELECT COALESCE(AVG(amount), 0) FROM expenses", BigDecimal.class);
        summary.put("averageAmount", avgAmount);

        // Highest expense
        BigDecimal maxAmount = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(amount), 0) FROM expenses", BigDecimal.class);
        summary.put("highestExpense", maxAmount);

        // Category-wise totals
        List<Map<String, Object>> categoryTotals = jdbcTemplate.queryForList(
                "SELECT category, SUM(amount) AS total, COUNT(*) AS count FROM expenses GROUP BY category ORDER BY total DESC");
        summary.put("categoryBreakdown", categoryTotals);

        // Monthly totals (last 6 months)
        List<Map<String, Object>> monthlyTotals = jdbcTemplate.queryForList(
                "SELECT DATE_FORMAT(date, '%Y-%m') AS month, SUM(amount) AS total " +
                        "FROM expenses WHERE date >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH) " +
                        "GROUP BY DATE_FORMAT(date, '%Y-%m') ORDER BY month ASC");
        summary.put("monthlyTotals", monthlyTotals);

        return summary;
    }
}
