package com.crmbank.erp.mobile.hmet;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatButton;

import com.crmbank.erp.mobile.ApiService;
import com.crmbank.erp.mobile.BaseActivity;
import com.crmbank.erp.mobile.R;
import com.crmbank.erp.mobile.RetrofitClient;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * 🚀 [MHMET100U] 회의록 조회 프로그램 (모바일 - 조회 팝업 -> 기간/제목 입력 -> 회의 리스트 선택 -> 상세 조회)
 */
public class MHMET100U extends BaseActivity {

    private TextView tvMeetingDt, tvAudioFile;
    private EditText etMeetingTime, etLocation, etHostNm, etMeetingTit, etSttText, etSummary, etContent;
    private ApiService apiService;
    private String cmpycd = "COIT";

    @Override
    protected String getProgramTitle() {
        return "회의록 조회";
    }

    @Override
    protected String getProgramId() {
        return "HMET100U";
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hmet100u);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        cmpycd = prefs.getString("cmpycd", "COIT").trim();

        apiService = RetrofitClient.getApiService();

        TextView tvHeaderTitle = findViewById(R.id.tvHeaderTitle);
        if (tvHeaderTitle != null) tvHeaderTitle.setText("회의록 조회 (HMET100U)");

        tvMeetingDt = findViewById(R.id.tvMeetingDt);
        etMeetingTime = findViewById(R.id.etMeetingTime);
        etLocation = findViewById(R.id.etLocation);
        etHostNm = findViewById(R.id.etHostNm);
        etMeetingTit = findViewById(R.id.etMeetingTit);
        tvAudioFile = findViewById(R.id.tvAudioFile);
        etSttText = findViewById(R.id.etSttText);
        etSummary = findViewById(R.id.etSummary);
        etContent = findViewById(R.id.etContent);

        AppCompatButton btnSearch = findViewById(R.id.btnSearch);
        btnSearch.setOnClickListener(v -> showMeetingSearchPopup());
    }

    private void showDatePicker(TextView targetView) {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            String dateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
            targetView.setText(dateStr);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    /**
     * 1단계: 조회 팝업 -> 기간 및 회의제목 입력 후 조회
     */
    private void showMeetingSearchPopup() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_hsaa_search, null);
        builder.setView(dialogView);

        TextView tvPopTitle = dialogView.findViewById(R.id.tvPopTitle);
        if (tvPopTitle != null) tvPopTitle.setText("회의록 조회");

        TextView tvPopDateLabel = dialogView.findViewById(R.id.tvPopDateLabel);
        if (tvPopDateLabel != null) tvPopDateLabel.setText("회의기간");

        TextView tvStart = dialogView.findViewById(R.id.tvPopStartDate);
        TextView tvEnd = dialogView.findViewById(R.id.tvPopEndDate);
        EditText etSch = dialogView.findViewById(R.id.etPopSearch);
        if (etSch != null) etSch.setHint("회의제목 또는 안건 검색");

        ListView lv = dialogView.findViewById(R.id.lvPopList);

        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        tvEnd.setText(sdf.format(cal.getTime()));
        cal.add(Calendar.MONTH, -1);
        tvStart.setText(sdf.format(cal.getTime()));

        tvStart.setOnClickListener(v -> showDatePicker(tvStart));
        tvEnd.setOnClickListener(v -> showDatePicker(tvEnd));

        List<Map<String, Object>> popList = new ArrayList<>();
        BaseAdapter popAdapter = new BaseAdapter() {
            @Override public int getCount() { return popList.size(); }
            @Override public Object getItem(int p) { return popList.get(p); }
            @Override public long getItemId(int p) { return p; }
            @Override public View getView(int p, View v, ViewGroup pr) {
                if (v == null) v = LayoutInflater.from(pr.getContext()).inflate(R.layout.item_hsaa_pop, pr, false);
                Map<String, Object> item = popList.get(p);
                TextView tvCust = v.findViewById(R.id.tvPopCustNm);
                TextView tvTitle = v.findViewById(R.id.tvPopSalesTitle);
                TextView tvTime = v.findViewById(R.id.tvPopAddTime);

                String dtStr = getStringVal(item, "meetingdt");
                String titleStr = getStringVal(item, "meetingtit");
                if (titleStr.isEmpty()) titleStr = getStringVal(item, "title");
                String hostStr = getStringVal(item, "hostnm");

                if (tvCust != null) tvCust.setText(dtStr);
                if (tvTitle != null) tvTitle.setText(titleStr + (hostStr.isEmpty() ? "" : " (" + hostStr + ")"));
                if (tvTime != null) tvTime.setText(getStringVal(item, "meetingid"));
                return v;
            }
        };
        lv.setAdapter(popAdapter);

        AlertDialog dialog = builder.create();

        dialogView.findViewById(R.id.btnPopSearch).setOnClickListener(v -> {
            String sdate = tvStart.getText().toString().replace("-", "");
            String edate = tvEnd.getText().toString().replace("-", "");
            String keyword = etSch.getText().toString().trim();

            Map<String, Object> params = new HashMap<>();
            params.put("cmpycd", cmpycd);
            params.put("sdate", sdate);
            params.put("edate", edate);
            params.put("meetingtit", keyword);
            params.put("title", keyword);

            apiService.getHmetMaster(params).enqueue(new Callback<List<Map<String, Object>>>() {
                @Override
                public void onResponse(@NonNull Call<List<Map<String, Object>>> call, @NonNull Response<List<Map<String, Object>>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        popList.clear();
                        popList.addAll(response.body());
                        popAdapter.notifyDataSetChanged();
                        if (popList.isEmpty()) {
                            Toast.makeText(MHMET100U.this, "조회된 회의록이 없습니다.", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(MHMET100U.this, "조회 실패", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<List<Map<String, Object>>> call, @NonNull Throwable t) {
                    Toast.makeText(MHMET100U.this, "네트워크 오류: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });

        // 2단계: 회의 리스트 선택 -> 상세 조회
        lv.setOnItemClickListener((parent, view, position, id) -> {
            Map<String, Object> item = popList.get(position);
            populateDetail(item);
            dialog.dismiss();
            Toast.makeText(MHMET100U.this, "회의록이 선택되었습니다.", Toast.LENGTH_SHORT).show();
        });

        View btnPopClose = dialogView.findViewById(R.id.btnPopClose);
        if (btnPopClose != null) btnPopClose.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void populateDetail(Map<String, Object> item) {
        if (item == null) return;
        tvMeetingDt.setText(getStringVal(item, "meetingdt"));
        etMeetingTime.setText(getStringVal(item, "meetingtime"));
        etLocation.setText(getStringVal(item, "location"));
        etHostNm.setText(getStringVal(item, "hostnm"));
        
        String tit = getStringVal(item, "meetingtit");
        if (tit.isEmpty()) tit = getStringVal(item, "title");
        etMeetingTit.setText(tit);
        
        String audioPath = getStringVal(item, "audio_file_path");
        if (audioPath.isEmpty()) audioPath = getStringVal(item, "audiofilepath");
        tvAudioFile.setText(audioPath.isEmpty() ? "첨부된 녹취 파일 없음" : audioPath);
        
        String stt = getStringVal(item, "stt_text");
        if (stt.isEmpty()) stt = getStringVal(item, "stttext");
        etSttText.setText(stt);
        
        String summary = getStringVal(item, "summary");
        if (summary.isEmpty()) summary = getStringVal(item, "aisummary");
        etSummary.setText(summary);
        
        etContent.setText(getStringVal(item, "content"));
    }

    private String getStringVal(Map<String, Object> map, String key) {
        if (map == null || key == null) return "";
        Object val = map.get(key);
        if (val == null) val = map.get(key.toLowerCase(Locale.ROOT));
        if (val == null) val = map.get(key.toUpperCase(Locale.ROOT));
        return val != null ? String.valueOf(val).trim() : "";
    }
}
