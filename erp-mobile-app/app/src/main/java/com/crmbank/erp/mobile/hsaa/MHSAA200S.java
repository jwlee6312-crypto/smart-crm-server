package com.crmbank.erp.mobile.hsaa;

import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.crmbank.erp.mobile.ApiResponse;
import com.crmbank.erp.mobile.ApiService;
import com.crmbank.erp.mobile.BaseActivity;
import com.crmbank.erp.mobile.R;
import com.crmbank.erp.mobile.RetrofitClient;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * 🚀 [MHSAA200S] 영업실적 현황 (모바일 전용 정밀 드릴다운 연동)
 */
@SuppressLint({"SetTextI18n", "NotifyDataSetChanged", "DefaultLocale", "SimpleDateFormat"})
@SuppressWarnings({"unused", "FieldCanBeLocal"})
public class MHSAA200S extends BaseActivity {

    private TextView tvYymm, tvPlanAmt, tvRealAmtSum;
    private TextView tvSuccessCnt, tvFailCnt, tvHoldCnt, tvGiveUpCnt;
    private Spinner spUser;
    private LinearLayout llPerfList;

    private ApiService apiService;
    private String cmpycd, currentUserId, userGrp;
    private final List<Map<String, Object>> userList = new ArrayList<>();
    private final List<Map<String, Object>> perfList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mhsaa200s);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        cmpycd = prefs.getString("cmpycd", "coit").trim();
        currentUserId = prefs.getString("userId", "");
        userGrp = prefs.getString("usergrp", "");
        apiService = RetrofitClient.getApiService();

        initViews();
        loadUsers();
        
        // 초기 년월 설정 (당월)
        tvYymm.setText(new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(new Date()));
        
        search("ALL");
    }

    private void initViews() {
        tvYymm = findViewById(R.id.tvYymm);
        tvPlanAmt = findViewById(R.id.tvPlanAmt);
        tvRealAmtSum = findViewById(R.id.tvRealAmtSum);
        
        tvSuccessCnt = findViewById(R.id.tvSuccessCnt);
        tvFailCnt = findViewById(R.id.tvFailCnt);
        tvHoldCnt = findViewById(R.id.tvHoldCnt);
        tvGiveUpCnt = findViewById(R.id.tvGiveUpCnt);
        
        spUser = findViewById(R.id.spUser);
        llPerfList = findViewById(R.id.llPerfList);

        findViewById(R.id.btnSearch).setOnClickListener(v -> search("ALL"));

        // 년월 선택 팝업
        tvYymm.setOnClickListener(v -> showDatePicker());

        // 카드/건수 터치 시 해당 상태 상세 목록 드릴다운 (백엔드 파라미터 규격 적용)
        if (tvSuccessCnt != null && tvSuccessCnt.getParent() != null) {
            ((View) tvSuccessCnt.getParent()).setOnClickListener(v -> search("900"));
        }
        if (tvFailCnt != null && tvFailCnt.getParent() != null) {
            ((View) tvFailCnt.getParent()).setOnClickListener(v -> search("910"));
        }
        if (tvHoldCnt != null && tvHoldCnt.getParent() != null) {
            ((View) tvHoldCnt.getParent()).setOnClickListener(v -> search("920"));
        }
        if (tvGiveUpCnt != null && tvGiveUpCnt.getParent() != null) {
            ((View) tvGiveUpCnt.getParent()).setOnClickListener(v -> search("930"));
        }
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            String selected = String.format("%04d-%02d", year, month + 1);
            tvYymm.setText(selected);
            search("ALL");
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void loadUsers() {
        apiService.getHsaaUsers().enqueue(new Callback<ApiResponse<List<Map<String, Object>>>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<List<Map<String, Object>>>> call, @NonNull Response<ApiResponse<List<Map<String, Object>>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    userList.clear();
                    
                    boolean isManager = "000".equals(userGrp) || "610".equals(userGrp) || "660".equals(userGrp);
                    
                    if (isManager) {
                        Map<String, Object> all = new HashMap<>();
                        all.put("userid", ""); all.put("usernm", "전체");
                        userList.add(all);
                    }

                    userList.addAll(response.body().getData());

                    List<String> names = new ArrayList<>();
                    int defaultIdx = 0;
                    for (int i = 0; i < userList.size(); i++) {
                        Map<String, Object> u = userList.get(i);
                        names.add(getStringVal(u, "usernm"));
                        if (getStringVal(u, "userid").equals(currentUserId)) {
                            defaultIdx = i;
                        }
                    }
                    
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(MHSAA200S.this, R.layout.item_spinner, names);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spUser.setAdapter(adapter);
                    
                    spUser.setSelection(defaultIdx);
                    
                    if (!isManager) {
                        spUser.setEnabled(false);
                    }
                    
                    search("ALL");
                }
            }
            @Override public void onFailure(@NonNull Call<ApiResponse<List<Map<String, Object>>>> call, @NonNull Throwable t) {}
        });
    }

    private void search(String code) {
        String dateText = tvYymm.getText().toString();
        if (dateText.isEmpty()) {
            Toast.makeText(this, "년월을 선택하세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        String yymm = dateText.replace("-", "");
        String targetUserid = "";
        
        if (spUser.getSelectedItem() != null && spUser.getSelectedItemPosition() >= 0 && spUser.getSelectedItemPosition() < userList.size()) {
            targetUserid = getStringVal(userList.get(spUser.getSelectedItemPosition()), "userid");
        }
        
        boolean isManager = "000".equals(userGrp) || "610".equals(userGrp) || "660".equals(userGrp);
        if (targetUserid.isEmpty() && !isManager) {
            targetUserid = currentUserId;
        }

        fetchStats(yymm, targetUserid);
        fetchDetails(yymm, targetUserid, code);
    }

    private void fetchStats(String yymm, String targetUserid) {
        Map<String, Object> p = new HashMap<>();
        p.put("yymm", yymm);
        p.put("userid", targetUserid);
        
        apiService.getHsaaDashboardStats(p).enqueue(new Callback<ApiResponse<List<Map<String, Object>>>>() {
            @Override public void onResponse(@NonNull Call<ApiResponse<List<Map<String, Object>>>> call, @NonNull Response<ApiResponse<List<Map<String, Object>>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    DecimalFormat df = new DecimalFormat("#,###");
                    tvPlanAmt.setText("0"); tvRealAmtSum.setText("0");
                    tvSuccessCnt.setText("0"); tvFailCnt.setText("0"); tvHoldCnt.setText("0"); tvGiveUpCnt.setText("0");
                    
                    for (Map<String, Object> stat : response.body().getData()) {
                        String gubun = getStringVal(stat, "gubun");
                        String code = getStringVal(stat, "code");
                        double val = getDoubleVal(stat, "val");
                        
                        if ("G6".equalsIgnoreCase(gubun)) {
                            if ("300".equals(code)) tvPlanAmt.setText(df.format(val));
                            if ("200".equals(code)) tvRealAmtSum.setText(df.format(val));
                        }
                        
                        if ("G4".equalsIgnoreCase(gubun)) {
                            if ("900".equals(code)) tvSuccessCnt.setText(String.valueOf((int)val));
                            if ("910".equals(code)) tvFailCnt.setText(String.valueOf((int)val));
                            if ("920".equals(code)) tvHoldCnt.setText(String.valueOf((int)val));
                            if ("930".equals(code)) tvGiveUpCnt.setText(String.valueOf((int)val));
                        }
                    }
                }
            }
            @Override public void onFailure(@NonNull Call<ApiResponse<List<Map<String, Object>>>> call, @NonNull Throwable t) {}
        });
    }

    private void fetchDetails(String yymm, String targetUserid, String code) {
        Map<String, Object> p = new HashMap<>();
        p.put("yymm", yymm);
        p.put("userid", targetUserid);
        p.put("gubun", "200");
        p.put("code", code != null ? code : "ALL");
        p.put("code1", "RESULT");

        apiService.getHsaaDashboardList(p).enqueue(new Callback<ApiResponse<List<Map<String, Object>>>>() {
            @Override public void onResponse(@NonNull Call<ApiResponse<List<Map<String, Object>>>> call, @NonNull Response<ApiResponse<List<Map<String, Object>>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    perfList.clear();
                    perfList.addAll(response.body().getData());
                    refreshPerfList();
                } else {
                    perfList.clear();
                    refreshPerfList();
                }
            }
            @Override public void onFailure(@NonNull Call<ApiResponse<List<Map<String, Object>>>> call, @NonNull Throwable t) {
                perfList.clear();
                refreshPerfList();
            }
        });
    }

    private void refreshPerfList() {
        llPerfList.removeAllViews();
        if (perfList.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("조회된 영업 실적 내역이 없습니다.");
            tvEmpty.setPadding(30, 40, 30, 40);
            tvEmpty.setGravity(android.view.Gravity.CENTER);
            tvEmpty.setTextColor(0xFF888888);
            llPerfList.addView(tvEmpty);
            return;
        }

        DecimalFormat df = new DecimalFormat("#,###");
        for (Map<String, Object> item : perfList) {
            View v = getLayoutInflater().inflate(R.layout.item_mhsaa200s, llPerfList, false);
            ((TextView) v.findViewById(R.id.tvCustNm)).setText(getStringVal(item, "custnm"));
            ((TextView) v.findViewById(R.id.tvSalesTitle)).setText(getStringVal(item, "salestitle"));
            ((TextView) v.findViewById(R.id.tvUserNm)).setText(getStringVal(item, "usernm"));
            
            double fore = getDoubleVal(item, "foreamt");
            double real = getDoubleVal(item, "realamt");
            
            ((TextView) v.findViewById(R.id.tvForeAmt)).setText(df.format(fore));
            ((TextView) v.findViewById(R.id.tvRealAmt)).setText(df.format(real));
            
            TextView tvState = v.findViewById(R.id.tvState);
            String statenm = getStringVal(item, "statenm");
            if (statenm.isEmpty()) statenm = getStringVal(item, "state");
            tvState.setText(statenm);
            
            llPerfList.addView(v);
        }
    }

    private String getStringVal(Map<String, Object> map, String key) {
        if (map == null || key == null) return "";
        Object val = map.get(key);
        if (val == null) val = map.get(key.toLowerCase());
        if (val == null) val = map.get(key.toUpperCase());
        return val != null ? String.valueOf(val).trim() : "";
    }

    private double getDoubleVal(Map<String, Object> map, String key) {
        try { return Double.parseDouble(getStringVal(map, key).replace(",", "")); } catch (Exception e) { return 0.0; }
    }

    @Override protected String getProgramTitle() { return "영업실적 현황"; }
    @Override protected String getProgramId() { return "MHSAA200S"; }
}
